# Testing rules

- Run `./gradlew test assembleRelease` after every change; report the test count.
- A change to `app/src/main/cpp/` also runs `./tools/native-host-tests/run.sh`.
- New pure logic gets a unit test in `app/src/test/java/com/babadogan/aynacast/tv/`.
- What only a real sender shows (picture, sound, Apple's behaviour, remote control) is tried on a
  TV with `LIVE_ADB_TESTS.md`, and only when the user asks for it.
- A feature that was not tried with a real device is reported as not tried.
