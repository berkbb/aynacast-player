package com.babadogan.aynacast.tv.session

import android.graphics.Bitmap
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ConnectionStatus {
    IDLE,
    WAITING_FOR_STREAM,
    STREAMING,
    DISCONNECTED
}

data class ClientMetadata(
    val deviceName: String = "Apple Device",
    val ipAddress: String = "",
    val resolutionWidth: Int = 1920,
    val resolutionHeight: Int = 1080,
    val fps: Int = 60,
    val bitrateMbps: Float = 0.0f,
    /** MediaCodec in use; empty until the first decoder starts. */
    val decoderName: String = "",
    val isSoftwareDecoder: Boolean = false
)

/** Track the sender is streaming (audio-only AirPlay), shown on the Now Playing screen. */
data class NowPlaying(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artwork: Bitmap? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    /** SystemClock.elapsedRealtime() when [positionMs] was reported. */
    val positionUpdatedAtMs: Long = 0L
) {
    val hasContent: Boolean get() = title.isNotBlank() || artist.isNotBlank() || artwork != null

    /**
     * The track as it stands when the sender paused, the last audio having come at
     * [lastPacketAtMs]: the position it had reached then. Senders report the position when a track
     * starts or is moved in, not while it plays, so the last report can be minutes old.
     */
    fun pausedAt(lastPacketAtMs: Long): NowPlaying {
        if (durationMs <= 0L || positionUpdatedAtMs <= 0L || lastPacketAtMs <= positionUpdatedAtMs) return this
        val reached = (positionMs + (lastPacketAtMs - positionUpdatedAtMs)).coerceIn(0L, durationMs)
        return copy(positionMs = reached, positionUpdatedAtMs = lastPacketAtMs)
    }

    /** The paused track playing again at [nowMs]: counted on from here, not through the pause. */
    fun resumedAt(nowMs: Long): NowPlaying =
        if (durationMs <= 0L || positionUpdatedAtMs <= 0L) this else copy(positionUpdatedAtMs = nowMs)

    /**
     * This track as audio starts to flow at [nowMs]. [held] is a position the sender reported while
     * nothing played (position to duration, in ms); [paused] is the track kept from before the
     * pause. The held report wins; without one, a track that lost its place (the sender set its
     * stream up anew) takes it back from [paused] when it is the same track.
     */
    fun playingFrom(nowMs: Long, held: Pair<Long, Long>?, paused: NowPlaying?): NowPlaying = when {
        held != null -> copy(positionMs = held.first, durationMs = held.second, positionUpdatedAtMs = nowMs)
        durationMs <= 0L && paused != null && paused.durationMs > 0L && paused.title == title ->
            copy(positionMs = paused.positionMs, durationMs = paused.durationMs, positionUpdatedAtMs = nowMs)
        else -> resumedAt(nowMs)
    }
}

object AirPlaySessionManager {

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.IDLE)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    /** True while mirrored video is being received (audio-only AirPlay sessions keep this false). */
    private val _isVideoActive = MutableStateFlow(false)
    val isVideoActive: StateFlow<Boolean> = _isVideoActive.asStateFlow()

    /** True while the sender streams audio (music, or mirroring sound); the session can outlive it. */
    private val _isAudioActive = MutableStateFlow(false)
    val isAudioActive: StateFlow<Boolean> = _isAudioActive.asStateFlow()

    fun notifyAudioActive(active: Boolean) {
        _isAudioActive.value = active
    }

    /**
     * The track that was playing when the sender closed its audio stream while the session went
     * on: an iPhone does that when it is paused. The Now Playing screen closes then, as before,
     * but the system media session keeps this track as paused, so it can be played again from
     * the TV.
     */
    private val _pausedTrack = MutableStateFlow<NowPlaying?>(null)
    val pausedTrack: StateFlow<NowPlaying?> = _pausedTrack.asStateFlow()

    /** The sender closed its audio stream; the session itself may go on. */
    fun notifyAudioStopped() {
        synchronized(flowLock) {
            val track = _nowPlaying.value.pausedAt(lastAudioPacketAtMs)
            // A paused sender sets its stream up and closes it again now and then without playing:
            // the track kept from the real pause stays, with its place
            if (track.hasContent && (track.durationMs > 0L || _pausedTrack.value == null)) _pausedTrack.value = track
            _nowPlaying.value = NowPlaying()
        }
    }

    /** A position the sender reported while no audio flowed, waiting for the audio to start. */
    private var heldProgress: Pair<Long, Long>? = null

    private val _clientMetadata = MutableStateFlow(ClientMetadata())
    val clientMetadata: StateFlow<ClientMetadata> = _clientMetadata.asStateFlow()

    private val _currentFps = MutableStateFlow(0)
    val currentFps: StateFlow<Int> = _currentFps.asStateFlow()

    /** True while the daemon service is running and its AirPlay server is listening. */
    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    /** Sender volume as a 0..1 slider position; [changeId] changes with every change. */
    data class SenderVolume(val level: Float = 1f, val changeId: Long = 0L)

    private val _senderVolume = MutableStateFlow(SenderVolume())
    val senderVolume: StateFlow<SenderVolume> = _senderVolume.asStateFlow()

    fun notifyVolumeChanged(level: Float) {
        _senderVolume.update { SenderVolume(level, it.changeId + 1) }
    }

    private val _nowPlaying = MutableStateFlow(NowPlaying())
    val nowPlaying: StateFlow<NowPlaying> = _nowPlaying.asStateFlow()

    /** elapsedRealtime of the last audio packet; tells the UI whether music is advancing or paused. */
    @Volatile
    var lastAudioPacketAtMs: Long = 0L
        private set

    /**
     * True while audio packets keep arriving. [isAudioActive] only says a stream is set up: a
     * sender that pauses keeps its stream and just stops sending.
     */
    private val _isAudioFlowing = MutableStateFlow(false)
    val isAudioFlowing: StateFlow<Boolean> = _isAudioFlowing.asStateFlow()

    private val flowLock = Any()

    /** Called on the audio thread for every packet; takes the lock only when playing starts again. */
    fun notifyAudioPacket() {
        val now = SystemClock.elapsedRealtime()
        lastAudioPacketAtMs = now
        if (_isAudioFlowing.value) return
        synchronized(flowLock) {
            if (_isAudioFlowing.value) return
            val held = heldProgress
            val paused = _pausedTrack.value
            heldProgress = null
            _pausedTrack.value = null
            _nowPlaying.update { it.playingFrom(now, held, paused) }
            _isAudioFlowing.value = true
        }
    }

    /** To be called a few times a second during a session: notices that the packets stopped. */
    fun refreshAudioFlowing() {
        synchronized(flowLock) {
            if (!_isAudioFlowing.value) return
            val last = lastAudioPacketAtMs
            if (audioIsFlowing(last, SystemClock.elapsedRealtime())) return
            _nowPlaying.update { it.pausedAt(last) }
            _isAudioFlowing.value = false
        }
    }

    /** Packets within the last [AUDIO_FLOWING_WINDOW_MS] count as playing. */
    fun audioIsFlowing(lastPacketAtMs: Long, nowMs: Long): Boolean =
        lastPacketAtMs > 0L && nowMs - lastPacketAtMs < AUDIO_FLOWING_WINDOW_MS

    const val AUDIO_FLOWING_WINDOW_MS = 1_000L

    fun updateNowPlayingMetadata(title: String, artist: String, album: String) {
        _nowPlaying.update { it.copy(title = title, artist = artist, album = album) }
    }

    fun updateNowPlayingArtwork(artwork: Bitmap?) {
        _nowPlaying.update { it.copy(artwork = artwork) }
    }

    fun updateNowPlayingProgress(positionMs: Long, durationMs: Long) {
        synchronized(flowLock) {
            // A paused iPhone reports a position that runs on through the pause (seen live: 27 s
            // ahead after 27 s paused). What a sender reports while nothing plays is kept back and
            // used when its audio starts; the place shown meanwhile is the one reached at the pause.
            val paused = !_isAudioFlowing.value && (_pausedTrack.value != null || _nowPlaying.value.durationMs > 0L)
            if (paused) {
                heldProgress = positionMs to durationMs
                return
            }
            heldProgress = null
            _nowPlaying.update {
                it.copy(positionMs = positionMs, durationMs = durationMs, positionUpdatedAtMs = SystemClock.elapsedRealtime())
            }
        }
    }

    fun clearNowPlaying() {
        _nowPlaying.value = NowPlaying()
    }

    fun notifyServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun notifyClientConnected(deviceName: String, ipAddress: String) {
        _clientMetadata.update { it.copy(
            deviceName = deviceName.ifBlank { "iPhone / Mac" },
            ipAddress = ipAddress
        ) }
        _connectionStatus.value = ConnectionStatus.WAITING_FOR_STREAM
    }

    fun notifyStreamStarted() {
        _isStreaming.value = true
        _connectionStatus.value = ConnectionStatus.STREAMING
    }

    fun notifyVideoStarted() {
        _pausedTrack.value = null
        heldProgress = null
        _isVideoActive.value = true
    }

    fun notifyVideoStopped() {
        _isVideoActive.value = false
        _currentFps.value = 0
    }

    fun notifyStreamStopped() {
        _isStreaming.value = false
        _isVideoActive.value = false
        _isAudioActive.value = false
        _isAudioFlowing.value = false
        _pausedTrack.value = null
        heldProgress = null
        _currentFps.value = 0
        _nowPlaying.value = NowPlaying()
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
    }

    fun updateMetrics(fps: Int, bitrateMbps: Float) {
        _currentFps.value = fps
        _clientMetadata.update { it.copy(
            fps = fps,
            bitrateMbps = bitrateMbps
        ) }
    }

    fun setDisplayResolution(width: Int, height: Int, fps: Int) {
        _clientMetadata.update { it.copy(
            resolutionWidth = width,
            resolutionHeight = height,
            fps = fps
        ) }
    }

    fun setDecoder(name: String, software: Boolean) {
        _clientMetadata.update { it.copy(decoderName = name, isSoftwareDecoder = software) }
    }

    fun resetToIdle() {
        _isStreaming.value = false
        _isVideoActive.value = false
        _connectionStatus.value = ConnectionStatus.IDLE
    }
}
