# Domain wiki

- **Receiver**: the TV advertises itself on the local network (`_airplay._tcp`, `_raop._tcp`, and a
  classic `_raop._tcp` entry for the macOS Music app) and listens on RTSP 7000, video TCP 7100 and
  audio UDP 7011. `AirPlayDaemonService` runs as a foreground service and starts on boot.
- **Session kinds**:
  - *Mirroring*: H.264 video and AAC audio; `AirPlayPlayerActivity` opens when video arrives.
  - *AirPlay audio*: music only; `NowPlayingActivity` shows title, artist, album, cover and progress.
  - *Video cast*: an app's AirPlay button sends a URL (or YouTube HLS); `VideoCastActivity` plays it
    with ExoPlayer and reports its state back to the sender.
- **One sender at a time**: the connection that sends RECORD first owns the session
  (`sessionConnection_`); a second device's requests do not take it over silently.
- **PIN pairing** (optional setting): devices pair with an on-screen code; classic AirPlay senders
  use the code as an HTTP Digest password. Wrong codes lock pairing for longer each time (5 minutes
  doubling to 24 hours, `PinLockout`); the count is stored and survives a restart.
- **Who may send what**: with the PIN off any device on the network may start a session. Even
  then only the session's owner changes it (volume, track details, cover art, teardown), audio is
  taken from the owner's address only, one address holds at most 12 connections, and bodies above
  64 KB are read only from the owner or a casting session that waits for playlists.
- **System media session** (`AirPlayMediaSession`): AirPlay audio and video casts are published to
  Android's media session so a launcher (OtagHome) shows and controls them. Mirroring publishes
  nothing.
  - Video cast: Play, Pause, Stop, and Seek / Fast forward / Rewind once the player is ready and
    the media has a length. The user reported on 2026-11-30 that these work on the TV (not
    measured from the logs).
  - AirPlay audio: Stop always; Play, Pause, Next, Previous only when the sender accepts remote
    control (below).
  - Playing or paused is told by the audio packets arriving (`AirPlaySessionManager.isAudioFlowing`):
    a paused sender keeps its stream open and stops sending.
- **Remote control of the sender** (`DacpRemote`): the sender's `DACP-ID` and `Active-Remote`
  headers come with RECORD; its control port is found over `_dacp._tcp` (service
  `iTunes_Ctrl_<DACP-ID>`), searched only during an audio-only session: by the network search and,
  because some TVs' Wi-Fi drops the multicast announcements that search needs, also by a DNS
  question for the SRV record sent to the sender's own address on port 5353. Commands are plain HTTP
  GETs (`/ctrl-int/1/play`, `pause`, `nextitem`, `previtem`) sent only to the address the stream
  comes from. Senders without the service keep Stop alone. Tried live on 2026-11-30:
  - iPhone (iOS, modern AirPlay): Play, Pause, Next and Previous all work. An iPad sends the same
    AirPlay 2 signal as an iPhone and is the same kind of sender to the receiver; it needs no
    handling of its own (not connected separately).
  - macOS Music app (classic AirPlay, RSA): Play and Pause work. `nextitem` is accepted, then the
    Mac stops sending audio and closes the session about twelve seconds later while its own window
    goes on as if it played; so Next and Previous are not offered to classic senders
    (`Dacp.canSkip`).
- **Pause differs by sender**: the Mac keeps its audio stream and sends FLUSH; an iPhone closes
  its audio stream (TEARDOWN of the stream, the session goes on). The track is then kept as
  `AirPlaySessionManager.pausedTrack` for the media session; the Now Playing screen closes.
- **Self-update**: About checks GitHub releases (`berkbb/aynacast-player`), downloads the APK for
  the TV's ABI, verifies its SHA-256 and hands it to the system installer; an optional quiet check
  (Off / Daily / Weekly) shows a banner on the home screen.
