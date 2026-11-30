package com.babadogan.aynacast.tv.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.session.NowPlaying
import com.babadogan.aynacast.tv.session.VideoCastSession
import com.babadogan.aynacast.tv.ui.NowPlayingActivity
import com.babadogan.aynacast.tv.ui.VideoCastActivity
import com.babadogan.aynacast.tv.ui.localization.AirPlayStrings

enum class MediaSessionMode { INACTIVE, AIRPLAY_AUDIO, VIDEO_CAST }

data class MediaSessionSnapshot(
    val mode: MediaSessionMode,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = PlaybackState.PLAYBACK_POSITION_UNKNOWN,
    val durationMs: Long = 0L,
    val actions: Long = 0L,
    /** SystemClock.elapsedRealtime() when [positionMs] was true; 0 when it is as of now. */
    val positionUpdatedAtMs: Long = 0L
)

/** What the system was last told about playback: enough to know where it believes the track is. */
data class PublishedPlayback(
    val state: Int,
    val actions: Long,
    val positionMs: Long,
    val updatedAtMs: Long,
    val speed: Float
) {
    /** Where the system, counting on by itself, takes the track to be at [nowMs]. */
    fun expectedAt(nowMs: Long): Long =
        if (positionMs < 0L) positionMs else positionMs + ((nowMs - updatedAtMs).coerceAtLeast(0L) * speed).toLong()
}

/**
 * True when the system has to be told again: the state or the actions changed, or the track is
 * somewhere else than the system would work out from the last report (a seek, a new track). The
 * system counts the position on by itself, so regular progress reports need no new call.
 */
fun playbackNeedsPublishing(previous: PublishedPlayback?, next: PublishedPlayback, nowMs: Long): Boolean {
    if (previous == null || previous.state != next.state || previous.actions != next.actions || previous.speed != next.speed) return true
    if ((previous.positionMs < 0L) != (next.positionMs < 0L)) return true
    if (next.positionMs < 0L) return false
    return kotlin.math.abs(previous.expectedAt(nowMs) - next.expectedAt(nowMs)) > POSITION_TOLERANCE_MS
}

private const val POSITION_TOLERANCE_MS = 1_500L

/**
 * Pure mapper from active AirPlay audio / video-cast session state to the system [MediaSession]
 * metadata and transport state so launchers like OtagHome can show and control playback.
 */
fun resolveMediaSessionSnapshot(
    isStreaming: Boolean,
    isVideoActive: Boolean,
    isAudioActive: Boolean,
    nowPlaying: NowPlaying,
    clientName: String,
    castMediaActive: Boolean,
    castPlayback: VideoCastSession.PlaybackInfo,
    language: AppLanguage,
    /** What the audio sender lets a remote do (see [DacpRemote]). */
    remoteControl: RemoteControl = RemoteControl.NONE,
    /** True while audio packets arrive; a paused sender keeps its stream ([isAudioActive]) open. */
    isAudioFlowing: Boolean = isAudioActive
): MediaSessionSnapshot {
    if (castMediaActive && castPlayback.state != VideoCastSession.State.STOPPED) {
        return MediaSessionSnapshot(
            mode = MediaSessionMode.VIDEO_CAST,
            title = AirPlayStrings.notificationVideoCastTitle(language),
            artist = clientName.ifBlank { AirPlayStrings.appName(language) },
            album = "AirPlay",
            isPlaying = castPlayback.state == VideoCastSession.State.PLAYING,
            isBuffering = castPlayback.state == VideoCastSession.State.LOADING,
            positionMs = (castPlayback.positionSec * 1000.0).toLong().coerceAtLeast(0L),
            durationMs = (castPlayback.durationSec * 1000.0).toLong().coerceAtLeast(0L),
            actions = PlaybackState.ACTION_PLAY or
                PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_STOP or
                // The cast is played here, so the TV can move in it as its own remote does, once
                // the player has the media and knows its length (not while loading, not live)
                if (castCanSeek(castPlayback)) {
                    PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_FAST_FORWARD or PlaybackState.ACTION_REWIND
                } else 0L
        )
    }

    if (isStreaming && !isVideoActive && (isAudioActive || nowPlaying.hasContent)) {
        return MediaSessionSnapshot(
            mode = MediaSessionMode.AIRPLAY_AUDIO,
            title = nowPlaying.title.ifBlank { AirPlayStrings.statusPlayingAudio(clientName, language) },
            artist = nowPlaying.artist.ifBlank { clientName.ifBlank { AirPlayStrings.appName(language) } },
            album = nowPlaying.album.ifBlank { "AirPlay" },
            isPlaying = isAudioActive && isAudioFlowing,
            positionMs = if (nowPlaying.durationMs > 0L) nowPlaying.positionMs.coerceAtLeast(0L) else PlaybackState.PLAYBACK_POSITION_UNKNOWN,
            // The sender reported this position a while ago; the system must count on from then
            positionUpdatedAtMs = if (nowPlaying.durationMs > 0L) nowPlaying.positionUpdatedAtMs else 0L,
            durationMs = nowPlaying.durationMs.coerceAtLeast(0L),
            // The music plays on the sender: beyond Stop, only what the sender lets a remote do
            actions = PlaybackState.ACTION_STOP or
                (if (remoteControl.playPause) {
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE
                } else 0L) or
                (if (remoteControl.skip) {
                    PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS
                } else 0L)
        )
    }

    return MediaSessionSnapshot(mode = MediaSessionMode.INACTIVE)
}

/** True when the cast's player is ready and the media has a length to move in. */
fun castCanSeek(playback: VideoCastSession.PlaybackInfo): Boolean =
    playback.readyToPlay && playback.durationSec > 0.0 && playback.state != VideoCastSession.State.LOADING

/** Where a cast lands after a step of [deltaSec] from [positionSec], kept inside the media. */
fun castSeekTarget(positionSec: Double, deltaSec: Double, durationSec: Double): Double {
    val target = (positionSec + deltaSec).coerceAtLeast(0.0)
    return if (durationSec > 0.0) target.coerceAtMost(durationSec) else target
}

/**
 * Publishes active AirPlay music and video-cast sessions as an Android system [MediaSession].
 * Guarded against OS session errors so daemon operation never depends on system media controls.
 */
internal class AirPlayMediaSession(
    context: Context,
    /** Asks the audio sender to play, pause or change track; see [DacpRemote.send]. */
    private val remote: (Dacp.Command) -> Unit = {}
) {

    companion object {
        private const val TAG = "AirPlayMediaSession"
        /** One Fast-forward or Rewind step in a cast, as the TV remote's left and right keys. */
        private const val SEEK_STEP_SEC = 10.0
        /** Presses closer together than this continue from the last target. */
        private const val STEP_CHAIN_MS = 1_500L
    }

    private var lastStepTargetSec = 0.0
    private var lastStepAtMs = 0L
    private var lastStepSequence = 0L

    /** A place in the cast was asked for: quick steps that follow continue from it. */
    private fun rememberCastTarget(sequence: Long, targetSec: Double) {
        lastStepSequence = sequence
        lastStepTargetSec = targetSec
        lastStepAtMs = SystemClock.elapsedRealtime()
    }

    private fun stepCast(deltaSec: Double) {
        val media = VideoCastSession.media.value ?: return
        val playback = VideoCastSession.playback.value
        if (!castCanSeek(playback)) return
        // Quick presses add up: the player's reported position lags behind a place just asked for
        val chained = media.sequence == lastStepSequence && SystemClock.elapsedRealtime() - lastStepAtMs < STEP_CHAIN_MS
        val target = castSeekTarget(if (chained) lastStepTargetSec else playback.positionSec, deltaSec, playback.durationSec)
        rememberCastTarget(media.sequence, target)
        VideoCastSession.seek(target)
    }

    private val appContext = context.applicationContext
    private val callbackHandler = Handler(Looper.getMainLooper())
    private val session: MediaSession? = runCatching {
        MediaSession(appContext, "AynaCastTV").apply {
            @Suppress("DEPRECATION")
            setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
            setCallback(
                object : MediaSession.Callback() {
                    override fun onPlay() {
                        if (VideoCastSession.media.value != null) VideoCastSession.setRate(1f)
                        else remote(Dacp.Command.PLAY)
                    }

                    override fun onPause() {
                        if (VideoCastSession.media.value != null) VideoCastSession.setRate(0f)
                        else remote(Dacp.Command.PAUSE)
                    }

                    override fun onSkipToNext() {
                        if (VideoCastSession.media.value == null) remote(Dacp.Command.NEXT)
                    }

                    override fun onSkipToPrevious() {
                        if (VideoCastSession.media.value == null) remote(Dacp.Command.PREVIOUS)
                    }

                    override fun onSeekTo(pos: Long) {
                        val media = VideoCastSession.media.value ?: return
                        val playback = VideoCastSession.playback.value
                        if (!castCanSeek(playback)) return
                        val target = castSeekTarget(pos / 1000.0, 0.0, playback.durationSec)
                        rememberCastTarget(media.sequence, target)
                        VideoCastSession.seek(target)
                    }

                    override fun onFastForward() = stepCast(SEEK_STEP_SEC)

                    override fun onRewind() = stepCast(-SEEK_STEP_SEC)

                    override fun onStop() {
                        AirPlayDaemonService.stopStreaming(appContext)
                    }
                },
                callbackHandler
            )
        }
    }.onFailure {
        Log.w(TAG, "MediaSession unavailable; continuing without system media controls", it)
    }.getOrNull()

    private data class MetadataKey(
        val mode: MediaSessionMode, val title: String, val artist: String, val album: String,
        val durationMs: Long, val artwork: Bitmap?
    )

    private var publishedMetadata: MetadataKey? = null
    private var publishedPlayback: PublishedPlayback? = null

    fun update(snapshot: MediaSessionSnapshot, artwork: Bitmap?) {
        val media = session ?: return
        runCatching {
            if (snapshot.mode == MediaSessionMode.INACTIVE) {
                publishedMetadata = null
                publishedPlayback = null
                media.setPlaybackState(
                    PlaybackState.Builder()
                        .setState(PlaybackState.STATE_STOPPED, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 0f)
                        .build()
                )
                media.isActive = false
                return
            }
            publishPlayback(media, snapshot)
            // The track's details (and its picture, parcelled whole) go out only when they change,
            // not with every progress report
            val key = MetadataKey(
                snapshot.mode, snapshot.title, snapshot.artist, snapshot.album, snapshot.durationMs,
                artwork?.takeIf { !it.isRecycled }
            )
            if (key == publishedMetadata) return

            val metaBuilder = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, snapshot.title)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, snapshot.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, snapshot.artist)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, snapshot.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, snapshot.album)
            if (snapshot.durationMs > 0L) {
                metaBuilder.putLong(MediaMetadata.METADATA_KEY_DURATION, snapshot.durationMs)
            }
            if (artwork != null && !artwork.isRecycled) {
                metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
                metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, artwork)
            }
            media.setMetadata(metaBuilder.build())
            media.setSessionActivity(activityIntentFor(snapshot.mode))
            media.isActive = true
            // Remembered only once it went through: a call that failed is made again next time
            publishedMetadata = key
        }.onFailure {
            Log.w(TAG, "Failed updating MediaSession state", it)
        }
    }

    private fun publishPlayback(media: MediaSession, snapshot: MediaSessionSnapshot) {
        val now = SystemClock.elapsedRealtime()
        val next = PublishedPlayback(
            state = when {
                snapshot.isBuffering -> PlaybackState.STATE_BUFFERING
                snapshot.isPlaying -> PlaybackState.STATE_PLAYING
                else -> PlaybackState.STATE_PAUSED
            },
            actions = snapshot.actions,
            positionMs = snapshot.positionMs,
            updatedAtMs = snapshot.positionUpdatedAtMs.takeIf { it in 1..now } ?: now,
            speed = if (snapshot.isPlaying) 1f else 0f
        )
        if (!playbackNeedsPublishing(publishedPlayback, next, now)) return
        media.setPlaybackState(
            PlaybackState.Builder()
                .setActions(next.actions)
                .setState(next.state, next.positionMs, next.speed, next.updatedAtMs)
                .build()
        )
        publishedPlayback = next
    }

    private fun activityIntentFor(mode: MediaSessionMode): PendingIntent {
        val intent: Intent = when (mode) {
            MediaSessionMode.AIRPLAY_AUDIO -> NowPlayingActivity.createIntent(appContext)
            MediaSessionMode.VIDEO_CAST -> VideoCastActivity.createIntent(appContext)
            MediaSessionMode.INACTIVE -> AirPlayDaemonService.settingsActivityIntent(appContext)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        return PendingIntent.getActivity(appContext, mode.ordinal, intent, flags)
    }

    fun release() {
        val media = session ?: return
        runCatching {
            callbackHandler.removeCallbacksAndMessages(null)
            media.isActive = false
            media.setCallback(null)
            media.release()
        }.onFailure {
            Log.w(TAG, "Failed releasing MediaSession", it)
        }
    }
}
