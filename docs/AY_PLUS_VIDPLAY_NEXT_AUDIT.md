# AY+ VidPlay — next engineering audit

## Scope

This pass starts from `AY-Plus-VidPlay-0.5.0-CI-Hardened.zip`. It does not claim an APK build or a physical-device test.

## Verified in this pass

- ZIP integrity: passed.
- JavaScript unit suite: 87/87 passed (`node --test web-tests/unit/*.test.js`).
- Chromium executable is present at `/usr/bin/chromium` and Python Playwright is installed.
- Browser regression runner starts, but this execution environment blocks top-level navigation with `net::ERR_BLOCKED_BY_ADMINISTRATOR`, including the configured local test origin. No browser assertions were reached; this is an environment block, not a passing browser test.
- `tools/run_kotlin_tests.sh` previously searched hard-coded Gradle library locations and failed before compiling tests. It now delegates to the project's Gradle wrapper and Android Gradle Plugin test task, using the same dependency resolution path as CI.
- Kotlin/JUnit tests remain unexecuted in this environment because no Android SDK is configured and the Gradle distribution/dependencies cannot be fetched here.

## Test commands

```bash
node --test web-tests/unit/*.test.js
./tools/run_kotlin_tests.sh
APP_ORIGIN=https://com.yadavjii.vidplus python web-tests/browser/run.py
./gradlew --no-daemon :app:lintDebug :app:assembleDebug
```

The Kotlin test helper requires `ANDROID_HOME` or `ANDROID_SDK_ROOT`, and the Android build requires the SDK platform/build tools configured by CI. The browser suite uses mocked YouTube API/player endpoints; it does not prove live YouTube behaviour.

## Next acceptance gates

1. GitHub Actions completes all JavaScript, browser, Kotlin/JUnit, lint and APK tasks successfully.
2. Install the generated debug APK on a physical Android device.
3. Verify first launch/privacy notice, API-key setup, search, home/explore feeds, channel/playlist navigation, player controls, fullscreen, back navigation and lifecycle recovery.
4. Verify Shorts shared links are converted to watch URLs and flagged Shorts are excluded without hiding ordinary short-duration videos.
5. Verify local history, saved videos, playlists, Incognito, import/export and erase-all behaviour.
6. Confirm no login, no mandatory paid service, no third-party in-app ad SDK, and no stream extraction/offline-download/ad-bypass feature.

## Known limits

- The official YouTube IFrame player remains controlled by YouTube, including any YouTube-served advertising and playback restrictions.
- YouTube Data API metadata does not provide a universal authoritative Shorts boolean. Filtering uses available positive evidence and cannot guarantee perfect classification.
- CI and mocked browser tests do not replace real-device testing against live YouTube services.
