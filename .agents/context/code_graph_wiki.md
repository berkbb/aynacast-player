# Code graph

Native core, `app/src/main/cpp/` (`libairplaycore.so`):
- `raop_rtsp_server.*` - RTSP 7000, `/info`, video TCP 7100, audio UDP 7011, session ownership,
  PIN gate, callbacks (`set…Callback`)
- `airplay_crypto.*`, `tweetnacl.*`, `aes.*` - pair-verify, session keys
- `video_cast.*` - URL / HLS video casting (FCUP)
- `raop_ntp.*`, `audio_rtp_buffer.*`, `alac.*`, `h264_stream_parser.*`, `dmap_parser.*`,
  `bplist_reader.*` - timing, audio reordering and decoding, video demux, metadata, plists
- `airplay_jni.cpp` - the bridge: every native callback is a method of
  `AirPlayNativeBridge.AirPlayNativeListener`, looked up by name and signature

Kotlin, `app/src/main/java/com/babadogan/aynacast/tv/`:
- `engine/` - `AirPlayNativeBridge` (JNI), `VideoDecoderEngine`, `AudioPlaybackEngine`,
  `PcmJitterOutput`, `AvSync`, `H264SpsParser`, `AirPortRsa`, `AirPlayFeatures`, `AirPlayAudioFormat`
- `service/` - `AirPlayDaemonService` (daemon, mDNS, the native listener), `AirPlayMediaSession`
  (system media session; `resolveMediaSessionSnapshot`, `playbackNeedsPublishing`, `castCanSeek`,
  `castSeekTarget`), `DacpRemote` (`Dacp` pure parts + discovery and sending), `BootReceiver`
- `session/` - `AirPlaySessionManager` (state flows, `NowPlaying`), `VideoCastSession`,
  `ScreenTransitions`
- `pairing/` - `PinPairingManager`, `PinPairingServer`, `PinLockout` (wrong-code count and lock,
  pure), `ClassicDigest`, `ServerIdentityStore`
- `settings/` - `AppSettingsRepository`
- `update/` - `SelfUpdate.kt` (`SelfUpdater`, `SelfUpdateLogic`, `UpdateSchedule`, `ApkDownloader`)
- `ui/` - `AirPlaySettingsActivity` (home, Settings, About), `AirPlayPlayerActivity`,
  `NowPlayingActivity`, `VideoCastActivity`, `PinCodeActivity`, dialogs and windows
- `ui/localization/` - `AppStrings` (interface), `StringsTr`, `StringsEn`, `StringsRo` (one table
  per language), `AirPlayStrings` (facade the screens call)
- `model/` - `AppLanguage` (with `locale`), `AppThemeMode`
- `util/` - device identity, display, DNS TXT records, storage format, notification permission

Tests: `app/src/test/java/com/babadogan/aynacast/tv/` (JVM unit tests),
`tools/native-host-tests/` (the C++ core driven over real sockets on the host).
