# Skill: verify a change

1. `./gradlew test assembleRelease --console=plain` (set `ANDROID_HOME` when there is no
   `local.properties`; the first build compiles the native core for three ABIs and takes minutes).
2. Read the totals from `app/build/test-results/testDebugUnitTest/*.xml` (tests, failures, errors).
3. Native core changed: `./tools/native-host-tests/run.sh`.
4. Fix any failure before reporting; after three failed attempts on the same problem, stop and ask
   the user.
5. For a release, run `./package_tv.sh release`: it stops with an error and leaves `dist/` empty
   when the signing certificate does not match `release-cert.sha256` or cannot be checked.
