# Independent audit — 0.5.0 CI-prepared

Date: 2026-12-01

## Verified in this environment

- JavaScript unit suite: **87/87 passed** (`node --test web-tests/unit/*.test.js`).
- Project ZIP and Gradle wrapper files are present.
- Android app source, manifest, WebViewAssetLoader configuration, navigation policy, Shorts Zero link parser, and CI workflow were inspected.
- No `addJavascriptInterface` bridge is present in `MainActivity.kt`.
- The app requests only `INTERNET` in its manifest.

## Not verified

- Android Gradle tasks (`:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`) could not start because the wrapper distribution download failed with `UnknownHostException: services.gradle.org`.
- No APK was produced in this environment.
- Kotlin/JUnit tests were not run independently here. The helper `tools/run_kotlin_tests.sh` assumes Gradle's internal library jars exist under `/opt/gradle/lib`; that assumption is environment-specific. CI instead runs the normal Gradle unit-test task.
- Browser/device playback, fullscreen, orientation, external-link routing, and lifecycle behaviour remain unverified on a physical Android device.

## Code-level observations

1. Shorts Zero uses a positive-evidence classifier. Duration alone does not remove a video, and the test suite explicitly protects ordinary short landscape videos. This is preferable to blanket duration filtering.
2. The API classifier relies in part on `player.embedWidth` and `player.embedHeight`. The result depends on YouTube returning useful embed dimensions; unavailable dimensions fall back to tags/title/description. Shorts detection is therefore best-effort, not a guarantee.
3. The DOM guard removes only nodes explicitly marked `data-short="true"` and rewrites recognised Shorts links. It does not independently identify every YouTube Shorts renderer in arbitrary YouTube DOM. This app's own API-rendered feeds are the main filtering surface; do not claim universal DOM-level coverage.
4. The API key is stored in WebView local storage and sent to Google in the request URL. The security document already records this risk. Restrict the key to YouTube Data API v3 and set a quota; never package a private server credential in the APK.
5. The CI workflow is a useful next verification path, but it has not run merely because the YAML file exists. A successful GitHub Actions run is still required before calling the Android build verified.

## Required next gates

- Run the committed GitHub Actions workflow and fix all actual compile, lint, and test failures it reports.
- Install the generated debug APK on at least one Android device and test: first launch/privacy notice, API key setup, search, normal video playback, comments, fullscreen, background/foreground pause, shared normal links, shared Shorts links, and back navigation.
- Test Shorts classification against a curated set of current Shorts, old Shorts, short landscape videos, square videos, live streams, and videos with incomplete metadata.
- Keep the release label at **not release-verified** until those gates pass.


## Follow-up audit — 2026-12-01

The received branding ZIP was re-opened and independently checked. The 87 JavaScript unit
tests pass. All six bundled app scripts pass Node syntax checks. The `gradlew` executable bit
was missing from the ZIP and has been restored. The Android build remains blocked in this
environment because `services.gradle.org` cannot be resolved. Playwright browser tests could not
be run because the system blocks browser navigation even to localhost. The CI workflow now
installs Playwright Chromium and executes the browser suite. This workflow change is not yet
validated by a GitHub Actions run.
