package com.babadogan.aynacast.tv

import com.babadogan.aynacast.tv.service.RemoteControl
import com.babadogan.aynacast.tv.session.AirPlaySessionManager
import com.babadogan.aynacast.tv.service.castCanSeek
import com.babadogan.aynacast.tv.service.playbackNeedsPublishing
import com.babadogan.aynacast.tv.service.PublishedPlayback
import android.media.session.PlaybackState
import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.service.MediaSessionMode
import com.babadogan.aynacast.tv.service.resolveMediaSessionSnapshot
import com.babadogan.aynacast.tv.session.NowPlaying
import com.babadogan.aynacast.tv.session.VideoCastSession
import com.babadogan.aynacast.tv.util.StorageFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AirPlayMediaSessionTest {

    @Test
    fun inactiveWhenNothingStreams() {
        val snapshot = resolveMediaSessionSnapshot(
            isStreaming = false,
            isVideoActive = false,
            isAudioActive = false,
            nowPlaying = NowPlaying(),
            clientName = "iPhone",
            castMediaActive = false,
            castPlayback = VideoCastSession.PlaybackInfo(),
            language = AppLanguage.TR
        )
        assertEquals(MediaSessionMode.INACTIVE, snapshot.mode)
    }

    @Test
    fun airPlayAudioPublishesMetadataAndStopAction() {
        val snapshot = resolveMediaSessionSnapshot(
            isStreaming = true,
            isVideoActive = false,
            isAudioActive = true,
            nowPlaying = NowPlaying(
                title = "Track",
                artist = "Artist",
                album = "Album",
                positionMs = 15_000L,
                durationMs = 180_000L
            ),
            clientName = "Berk iPhone",
            castMediaActive = false,
            castPlayback = VideoCastSession.PlaybackInfo(),
            language = AppLanguage.EN
        )
        assertEquals(MediaSessionMode.AIRPLAY_AUDIO, snapshot.mode)
        assertEquals("Track", snapshot.title)
        assertEquals("Artist", snapshot.artist)
        assertEquals("Album", snapshot.album)
        assertTrue(snapshot.isPlaying)
        assertEquals(15_000L, snapshot.positionMs)
        assertEquals(180_000L, snapshot.durationMs)
        assertEquals(PlaybackState.ACTION_STOP, snapshot.actions)
    }

    @Test
    fun mirroringVideoSuppressesAudioMediaSession() {
        val snapshot = resolveMediaSessionSnapshot(
            isStreaming = true,
            isVideoActive = true,
            isAudioActive = true,
            nowPlaying = NowPlaying(title = "Old"),
            clientName = "Mac",
            castMediaActive = false,
            castPlayback = VideoCastSession.PlaybackInfo(),
            language = AppLanguage.TR
        )
        assertEquals(MediaSessionMode.INACTIVE, snapshot.mode)
    }

    @Test
    fun videoCastMapsPlaybackStateAndActions() {
        val loading = resolveMediaSessionSnapshot(
            isStreaming = false,
            isVideoActive = false,
            isAudioActive = false,
            nowPlaying = NowPlaying(),
            clientName = "iPad",
            castMediaActive = true,
            castPlayback = VideoCastSession.PlaybackInfo(
                state = VideoCastSession.State.LOADING,
                durationSec = 120.0,
                positionSec = 5.0
            ),
            language = AppLanguage.EN
        )
        assertEquals(MediaSessionMode.VIDEO_CAST, loading.mode)
        // Still loading: nothing to move in yet
        assertEquals(0L, loading.actions and PlaybackState.ACTION_SEEK_TO)
        assertTrue(loading.isBuffering)
        assertFalse(loading.isPlaying)

        val playing = resolveMediaSessionSnapshot(
            isStreaming = false,
            isVideoActive = false,
            isAudioActive = false,
            nowPlaying = NowPlaying(),
            clientName = "iPad",
            castMediaActive = true,
            castPlayback = VideoCastSession.PlaybackInfo(
                state = VideoCastSession.State.PLAYING,
                durationSec = 120.0,
                positionSec = 42.5,
                readyToPlay = true
            ),
            language = AppLanguage.EN
        )
        assertFalse(playing.isBuffering)
        assertTrue(playing.isPlaying)
        assertEquals(42_500L, playing.positionMs)
        assertEquals(120_000L, playing.durationMs)
        assertTrue((playing.actions and PlaybackState.ACTION_PLAY_PAUSE) != 0L)
        assertTrue((playing.actions and PlaybackState.ACTION_STOP) != 0L)
        // The cast is played on the TV, so it can be moved in from the TV
        assertTrue((playing.actions and PlaybackState.ACTION_SEEK_TO) != 0L)
        assertTrue((playing.actions and PlaybackState.ACTION_FAST_FORWARD) != 0L)
        assertTrue((playing.actions and PlaybackState.ACTION_REWIND) != 0L)
    }

    @Test
    fun airPlayAudioOffersOnlyWhatTheSenderLetsARemoteDo() {
        fun audio(remoteControl: RemoteControl) = resolveMediaSessionSnapshot(
            isStreaming = true,
            isVideoActive = false,
            isAudioActive = true,
            nowPlaying = NowPlaying(title = "Track", artist = "Artist"),
            clientName = "iPhone",
            castMediaActive = false,
            castPlayback = VideoCastSession.PlaybackInfo(),
            language = AppLanguage.EN,
            remoteControl = remoteControl
        ).actions
        val playPause = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE
        val skip = PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        assertEquals(PlaybackState.ACTION_STOP, audio(RemoteControl.NONE))
        // A classic sender (the macOS Music app): Play and Pause, no change of track
        assertEquals(PlaybackState.ACTION_STOP or playPause, audio(RemoteControl(playPause = true, skip = false)))
        assertEquals(PlaybackState.ACTION_STOP or playPause or skip, audio(RemoteControl(playPause = true, skip = true)))
        // The music plays on the sender: the TV cannot move in the track
        assertEquals(0L, audio(RemoteControl(playPause = true, skip = true)) and PlaybackState.ACTION_SEEK_TO)
    }

    @Test
    fun storageFormatFormatsUnitsAndPercent() {
        assertEquals("0 MB", StorageFormat.formatBytes(0L, Locale.ROOT))
        assertEquals("512 MB", StorageFormat.formatBytes(512_000_000L, Locale.ROOT))
        assertEquals("4.5 GB", StorageFormat.formatBytes(4_500_000_000L, Locale.ROOT))
        assertEquals(75, StorageFormat.usedPercent(2_500_000_000L, 10_000_000_000L))
        assertEquals(0, StorageFormat.usedPercent(0L, 0L))
    }

    @Test
    fun audioPositionKeepsTheTimeTheSenderReportedIt() {
        val snapshot = resolveMediaSessionSnapshot(
            isStreaming = true,
            isVideoActive = false,
            isAudioActive = true,
            nowPlaying = NowPlaying(title = "Track", positionMs = 15_000L, durationMs = 180_000L, positionUpdatedAtMs = 4_200L),
            clientName = "iPhone",
            castMediaActive = false,
            castPlayback = VideoCastSession.PlaybackInfo(),
            language = AppLanguage.EN
        )
        assertEquals(4_200L, snapshot.positionUpdatedAtMs)
        // No length, no position: nothing to count on from
        val live = resolveMediaSessionSnapshot(
            isStreaming = true, isVideoActive = false, isAudioActive = true,
            nowPlaying = NowPlaying(title = "Radio", positionUpdatedAtMs = 4_200L),
            clientName = "iPhone", castMediaActive = false,
            castPlayback = VideoCastSession.PlaybackInfo(), language = AppLanguage.EN
        )
        assertEquals(0L, live.positionUpdatedAtMs)
    }

    @Test
    fun theSystemIsToldAgainOnlyWhenItWouldBeWrong() {
        val playing = PublishedPlayback(PlaybackState.STATE_PLAYING, actions = 7L, positionMs = 60_000L, updatedAtMs = 1_000L, speed = 1f)
        assertTrue(playbackNeedsPublishing(null, playing, 1_000L))
        // A progress report half a second on says what the system already works out
        val onTime = playing.copy(positionMs = 60_500L, updatedAtMs = 1_500L)
        assertFalse(playbackNeedsPublishing(playing, onTime, 1_500L))
        // An old report read late still agrees: both are counted on to now
        assertFalse(playbackNeedsPublishing(playing, playing, 31_000L))
        // A seek, a pause, new actions: told at once
        assertTrue(playbackNeedsPublishing(playing, playing.copy(positionMs = 120_000L, updatedAtMs = 1_500L), 1_500L))
        assertTrue(playbackNeedsPublishing(playing, playing.copy(state = PlaybackState.STATE_PAUSED, speed = 0f), 1_500L))
        assertTrue(playbackNeedsPublishing(playing, playing.copy(actions = 15L), 1_500L))
        // Position unknown on both sides: nothing to compare; known on one side only: told
        val unknown = playing.copy(positionMs = PlaybackState.PLAYBACK_POSITION_UNKNOWN)
        assertFalse(playbackNeedsPublishing(unknown, unknown.copy(updatedAtMs = 9_000L), 9_000L))
        assertTrue(playbackNeedsPublishing(unknown, playing, 1_500L))
        // Paused, the system does not count on
        val paused = playing.copy(state = PlaybackState.STATE_PAUSED, speed = 0f)
        assertEquals(60_000L, paused.expectedAt(500_000L))
        assertEquals(90_000L, playing.expectedAt(31_000L))
    }

    @Test
    fun aCastCanBeMovedInOnlyOnceItIsReadyAndHasALength() {
        val ready = VideoCastSession.PlaybackInfo(VideoCastSession.State.PLAYING, durationSec = 120.0, positionSec = 5.0, readyToPlay = true)
        assertTrue(castCanSeek(ready))
        assertTrue(castCanSeek(ready.copy(state = VideoCastSession.State.PAUSED)))
        assertFalse(castCanSeek(ready.copy(state = VideoCastSession.State.LOADING)))
        assertFalse(castCanSeek(ready.copy(readyToPlay = false)))
        // A live stream has no length
        assertFalse(castCanSeek(ready.copy(durationSec = 0.0)))
    }

    @Test
    fun aPausedSenderIsShownAsPausedThoughItsStreamStaysOpen() {
        fun audio(flowing: Boolean) = resolveMediaSessionSnapshot(
            isStreaming = true, isVideoActive = false, isAudioActive = true,
            nowPlaying = NowPlaying(title = "Track"), clientName = "iPhone",
            castMediaActive = false, castPlayback = VideoCastSession.PlaybackInfo(),
            language = AppLanguage.EN, remoteControl = RemoteControl(playPause = true, skip = false), isAudioFlowing = flowing
        )
        assertTrue(audio(flowing = true).isPlaying)
        val paused = audio(flowing = false)
        assertFalse(paused.isPlaying)
        // Still a session, with Play on offer
        assertEquals(MediaSessionMode.AIRPLAY_AUDIO, paused.mode)
        assertTrue((paused.actions and PlaybackState.ACTION_PLAY) != 0L)

        assertTrue(AirPlaySessionManager.audioIsFlowing(lastPacketAtMs = 10_000L, nowMs = 10_900L))
        assertFalse(AirPlaySessionManager.audioIsFlowing(lastPacketAtMs = 10_000L, nowMs = 11_000L))
        assertFalse(AirPlaySessionManager.audioIsFlowing(lastPacketAtMs = 0L, nowMs = 500L))
    }

    @Test
    fun aPauseKeepsThePlaceReachedAndResumingCountsOnFromIt() {
        // Reported at the start of the track, then played for 150 s
        val track = NowPlaying(title = "Track", positionMs = 0L, durationMs = 240_000L, positionUpdatedAtMs = 1_000L)
        val paused = track.pausedAt(lastPacketAtMs = 151_000L)
        assertEquals(150_000L, paused.positionMs)
        assertEquals(151_000L, paused.positionUpdatedAtMs)
        // A minute of pause is not played time
        val resumed = paused.resumedAt(nowMs = 211_000L)
        assertEquals(150_000L, resumed.positionMs)
        assertEquals(211_000L, resumed.positionUpdatedAtMs)
        // Never past the end; nothing to do without a length or a report
        assertEquals(240_000L, track.pausedAt(lastPacketAtMs = 900_000L).positionMs)
        assertEquals(track, track.pausedAt(lastPacketAtMs = 500L))
        val live = NowPlaying(title = "Radio")
        assertEquals(live, live.pausedAt(151_000L))
        assertEquals(live, live.resumedAt(211_000L))
    }

    @Test
    fun aSenderThatClosesItsAudioOnPauseStaysInTheMediaSessionAsPaused() {
        // What the media session is given after an iPhone paused: no audio stream, the kept track
        val paused = resolveMediaSessionSnapshot(
            isStreaming = true, isVideoActive = false, isAudioActive = false,
            nowPlaying = NowPlaying(title = "Track", artist = "Artist", positionMs = 30_000L, durationMs = 180_000L, positionUpdatedAtMs = 9_000L),
            clientName = "iPhone", castMediaActive = false,
            castPlayback = VideoCastSession.PlaybackInfo(), language = AppLanguage.EN,
            remoteControl = RemoteControl(playPause = true, skip = true), isAudioFlowing = false
        )
        assertEquals(MediaSessionMode.AIRPLAY_AUDIO, paused.mode)
        assertFalse(paused.isPlaying)
        assertEquals("Track", paused.title)
        assertEquals(30_000L, paused.positionMs)
        assertTrue((paused.actions and PlaybackState.ACTION_PLAY) != 0L)
        assertTrue((paused.actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L)
    }

    @Test
    fun audioStartingAgainTakesTheHeldReportOrThePlaceKeptAtThePause() {
        val kept = NowPlaying(title = "Track", positionMs = 66_000L, durationMs = 236_000L, positionUpdatedAtMs = 5_000L)
        // The sender set its stream up anew: only the title is back
        val fresh = NowPlaying(title = "Track")
        // A report held while paused wins, counted on from the first audio
        assertEquals(
            NowPlaying(title = "Track", positionMs = 66_100L, durationMs = 236_000L, positionUpdatedAtMs = 90_000L),
            fresh.playingFrom(nowMs = 90_000L, held = 66_100L to 236_000L, paused = kept)
        )
        // No report: the place kept at the pause, for the same track only
        assertEquals(66_000L, fresh.playingFrom(90_000L, null, kept).positionMs)
        assertEquals(90_000L, fresh.playingFrom(90_000L, null, kept).positionUpdatedAtMs)
        assertEquals(0L, NowPlaying(title = "Other").playingFrom(90_000L, null, kept).durationMs)
        // A sender that kept its stream (a Mac): counted on from the resume, not through the pause
        assertEquals(kept.copy(positionUpdatedAtMs = 90_000L), kept.playingFrom(90_000L, null, null))
    }
}
