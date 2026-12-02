# Reflexion log

- **A stream that is set up is not a stream that plays**: `isAudioActive` only says the audio
  stream exists. A paused sender keeps it and stops sending, so the media session showed "playing"
  and could never offer Play. Playing is told by the packets (`isAudioFlowing`).
- **A sender reports its position rarely**: at the start of a track and when it is moved in, not
  while it plays. A position published "as of now" runs behind, and a pause published from the last
  report jumps back. Keep the time of the report, freeze the place reached on pause
  (`NowPlaying.pausedAt`) and count on from the resume (`resumedAt`).
- **Only the session's owner names the sender**: RECORD from a second device also reached the new
  remote-control callback and would have pointed the TV's Play and Pause at that device. Callbacks
  that describe "the sender" fire only for the connection that owns the session.
- **NsdManager calls belong under the same lock as the state they follow**: deciding to stop a
  search under the lock and calling `stopServiceDiscovery` outside it let a stop overtake its
  start and leak the search.
- **Compare a repeated request by value**: a sender names itself again with every RECORD (resume
  after pause). Treating each as a new sender dropped the resolved control port every time.
- **Do not publish what did not change**: rebuilding the whole media session with every progress
  report cost four binder calls twice a second during a cast and re-parcelled the cover art.
  Metadata goes out when it changes, playback state when it changes or the position jumps
  (`playbackNeedsPublishing`).
- **Remember a publish only after it went through**: a cache key stored before the call made a
  failed publish permanent.
- **A cleanup must ask again when it runs**: the update cache cleanup checked "no download running"
  when it was queued and deleted the download that started in between.
- **Senders differ, so try each kind live**: the unit tests passed and the Mac accepted every DACP
  request, yet `nextitem` ended the macOS Music app's stream, and an iPhone closed its audio stream
  on pause, which emptied the media session and took the Play button with it. Both showed only
  with real devices; a remote-control feature is not done until an iPhone and a Mac were tried.
- **One file per language**: the texts lived in one file with a `when (lang)` per text. They are
  split into `StringsTr` / `StringsEn` / `StringsRo` behind `AppStrings`; a text missing in one
  language does not compile.
- **An exception on a server thread ends the app**: one `substr` on `npos` in the legacy `/play`
  parser, reached by a single request from any device on the network, terminated the process. Fix
  the parser and keep a `catch (...)` at every thread's edge (`logCaught`); a test throws from the
  harness's callbacks to prove the edge holds.
- **Bounds checks subtract, they do not add**: `offset + 4 + naluLen > length` is fine with a
  64-bit `size_t` and wraps on the 32-bit TVs the app ships to. The host tests are 64-bit, so the
  check is a template (`avccNalFits`) the harness runs with 32-bit sizes.
- **A counter that a lock resets is not a limit**: the PIN lock cleared its own count, so the
  five-minute lock repeated forever (about 2,600 guesses a day). Count until a success, make each
  lock longer, and store the count so a restart does not clear it.
- **A warning is not a gate**: the packaging script printed the signing mismatch and still left a
  finished-looking package in `dist/`. What must not be published has to fail the script.
