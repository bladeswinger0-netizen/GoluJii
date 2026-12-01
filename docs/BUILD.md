# Build

## Needs
- JDK 17, Android SDK Platform 35, internet access on first build.

## Commands
    echo "sdk.dir=/path/to/Android/sdk" > local.properties
    ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
    adb install -r app/build/outputs/apk/debug/app-debug.apk
Or open the folder in Android Studio and run `app`.

The wrapper files were generated offline with a local Gradle 8.14.3 and point to Gradle 8.11.1.
Check the jar against https://gradle.org/release-checksums/ and add `distributionSha256Sum` to
`gradle/wrapper/gradle-wrapper.properties`. To regenerate: `gradle wrapper --gradle-version 8.11.1`.

## Release
Create your own signing key outside the repository, configure signing in Android Studio, then run
`./gradlew :app:assembleRelease`. Do not commit keys.

## Tests without the Android SDK
    GRADLE_HOME=/path/to/gradle tools/run_tests.sh

## Web preview (sample data only)
    python3 tools/build_preview.py preview.html

## Device checklist (not yet run)
1. Install on Android 7, 11 and 15 or later. Check the font, blurred header and dock, scrolling smoothness and the app icon.
1. On the oldest device, check the look: a WebView older than Chrome 111 drops a few colour tints. Accept the privacy notice; share a link before accepting.
2. Add an API key; check Home, search, channel, playlist, comments.
3. Play a video: no error 153; fullscreen enter and exit; rotation; back button.
4. Check a vertical Short, a landscape 30-second video and a #shorts-tagged one.
5. Share a Shorts link and a normal link into the app, cold and while running.
6. Enable "Open by default", then press "Open on YouTube": it must not reopen AY+ VidPlay.
7. Leave the app during playback and while it is loading: no sound continues.
8. System dark and light theme; status bar, keyboard and cut-out spacing.

## Automated build (free-tier friendly)

The repository includes `.github/workflows/android-ci.yml`. GitHub Actions runs JavaScript syntax
and unit tests, Playwright browser integration and Shorts Zero regression tests, Android/JVM unit
tests, Android lint and a debug APK build on pushes, pull requests and manual dispatch. It uploads the debug APK as a workflow artifact for 14 days. GitHub-hosted runner
minutes and artifact availability are subject to the account's current free-tier limits; no paid
build service is required. This workflow has been updated but has **not yet been run**, so it is not
proof that the Android project compiles or that browser regressions pass in CI. The first successful CI run is the next build gate.

### Run Kotlin/JUnit tests

Use `./tools/run_kotlin_tests.sh` after configuring the Android SDK (`ANDROID_HOME` or `ANDROID_SDK_ROOT`). The helper delegates to `./gradlew :app:testDebugUnitTest`; it does not depend on a machine-specific Gradle installation path.
