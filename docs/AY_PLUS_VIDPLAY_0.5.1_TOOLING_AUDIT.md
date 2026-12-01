# AY+ VidPlay 0.5.1 — tooling and branding audit

## Changes

- Reworked `tools/run_tests.sh` so JavaScript checks always run and unavailable Android/browser suites are explicitly marked SKIP.
- Added strict mode so CI-like local checks can fail when optional test groups are unavailable.
- Browser integration is opt-in with `RUN_BROWSER_TESTS=1`, avoiding an automatic browser launch in restricted environments.
- Updated the standalone preview HTML title and Shorts Zero source comment to the current AY+ VidPlay brand.
- Updated build instructions to match the actual test runner behaviour.

## Verified in this environment

- JavaScript syntax: passed.
- JavaScript unit tests: 87/87 passed.
- Kotlin/JUnit: skipped; Android SDK variables are not configured.
- Browser regression: skipped by default; when attempted directly, Chromium navigation to the configured app origin was blocked by the execution environment before assertions ran.
- Android APK/lint: not run; Android SDK and Gradle distribution/dependencies are not available here.

## Release status

This is a source/tooling maintenance package, not a verified APK release. The next gate remains a successful GitHub Actions run and physical-device validation.
