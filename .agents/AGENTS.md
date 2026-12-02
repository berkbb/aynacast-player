# AGENTS.md - AynaCast TV Constitution

## Purpose and scope
AynaCast TV (`com.babadogan.aynacast.tv`) is an AirPlay receiver for Android TV and Google TV,
Android 8.0+ (API 26): screen mirroring, AirPlay audio and URL video casting from iPhone, iPad and
Mac. A native C++ core (`libairplaycore.so`) speaks the protocol; Kotlin and Jetpack Compose do the
rest. Every agent working here follows this file, the rules in `.agents/rules/`, the procedures in
`.agents/skills/` and the knowledge in `.agents/context/`.

## Core invariants

### 1. The receiver must keep receiving
- The daemon (`AirPlayDaemonService`) and the native server outlive every screen. Nothing optional
  (media session, remote control, update check, notifications) may stop a stream or the server:
  such code is guarded and degrades to "feature off".
- Native callbacks arrive on server threads, never on the main thread, and must not call back into
  `AirPlayNativeBridge`.
- Fallbacks and guards in the native core and the engines are there for hostile or broken input;
  do not remove one because it looks redundant.

### 2. No DRM circumvention
The app receives what a sender addresses to it. It does not decrypt, bypass or work around FairPlay
or any DRM-protected stream, and nothing is added that would. See `README.md` (Legal Disclaimer)
and `TRADEMARKS.md`.

### 3. Trilingual 1:1 texts, one file per language
Turkish (default), English and Romanian. Each language has its own file
(`ui/localization/StringsTr.kt`, `StringsEn.kt`, `StringsRo.kt`) behind the `AppStrings` interface,
and its own `strings.xml` (`values`, `values-en`, `values-ro`). See `rules/localization_rules.md`.

### 4. Tests are mandatory
`./gradlew test assembleRelease` must pass before a task is reported done; changes to the native
core also run `./tools/native-host-tests/run.sh`. Pure logic lives apart from Android classes and
gets a unit test. See `rules/testing_rules.md`.

### 5. Privacy and network
Local network only, plus GitHub for the update check. No analytics, no tracking. See
`rules/privacy_rules.md`.

### 6. The user's TV and devices
Never connect to, install on, or drive the user's TV over adb unless the user says so in the
current request. Commands sent to a sender (pause, next) change what plays on the user's own
device: say so before testing them.

### 7. Release signing
Installed TVs only accept updates signed with the certificate in `release-cert.sha256`. `package_tv.sh release`
refuses a package whose signature does not match or cannot be checked; never publish one built
with `AYNACAST_ALLOW_UNVERIFIED_SIGNING=1`.

### 8. English documentation
All Markdown files, including everything under `.agents/`, are written in English.

## Navigation
- `context/domain_wiki.md` - what the app does and how a session runs
- `context/code_graph_wiki.md` - which file does what
- `context/roadmap.md` - agreed next steps
- `context/user_rejected_spec.md` - ideas the user turned down
- `context/reflexion_memory_log.md` - mistakes made here and how to avoid them
- `rules/` - localisation, privacy and testing rules
- `skills/` - running the checks
- `DEVELOPMENT.md`, `LIVE_ADB_TESTS.md` - build setup, protocol notes and the live test plan
