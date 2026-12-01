# Test results — 0.5.0 (run 1 Dec 2026, Linux cloud workspace, JDK 21, Gradle 8.14.3 install)

## Ran and passed
| Suite | Result | Log |
|---|---|---|
| `node --check` on 5 scripts | passed | test-logs/run_tests.log |
| JavaScript unit tests | 87 passed, 0 failed | same |
| Kotlin JUnit (link parser, navigation policy) | 10 passed | same |
| Browser integration and Shorts Zero regression, 390 px and 1366 px, Chromium | 174 passed, 0 failed | same |

The browser suite serves the app at its Android address with its Content Security Policy.
YouTube's API, player and player script are stand-ins. Kotlin tests ran on the JVM with the
compiler shipped in Gradle, not through the Android Gradle plugin.

## Checks that the tests can fail
- Classifier disabled: 13 unit tests and 24 browser checks failed (before the review fixes).
- Incognito cache fix removed: its browser check failed at both widths.

## Attempted and failed
**Android build did not succeed.** The wrapper could not download Gradle (proxy 403) and the local
Gradle could not resolve Android Gradle Plugin 8.7.3 offline. No Kotlin or resource compilation
happened. Log: test-logs/android_build_attempt.log.

`MainActivity.kt` was parsed by the Kotlin compiler with no syntax errors. Type checking was not
possible, so unresolved Android references there were expected and prove nothing either way.
The 4 manifest and resource XML files were checked for well-formedness only.

## Not run
Gradle unit tests, Android lint, APK build, emulator or device tests, instrumented tests, real API
calls, real playback.

## Baseline of the supplied 0.2.0
Its browser suite: 26 passed, 16 failed (it expects Shorts on by default, the app had them off).
Log: test-logs/baseline_0.2.0_browser.log. Its Android build also failed here for lack of the plugin.

## Independent review
A separate agent read the project before the last round of fixes. It found no compile error by
reading, and nine defects: Shorts link saved to history; "Open on YouTube" could reopen the app;
no system dark theme; Incognito cache written later; erase left the cache; playback could start in
the background; preview builder broken; stale documentation; a lint-level theme attribute. All were
addressed. The fixes were tested where possible but not reviewed again. The 0.4.0 and 0.5.0 changes have not been
independently reviewed.

## CI added after the 0.5.0 test run
A GitHub Actions workflow now runs JavaScript tests, Android unit tests, lint and a debug APK build,
then uploads the APK artifact. It has not yet been triggered or verified. The 0.5.0 results above
remain the last observed test results; adding a workflow does not change them.


## Independent recheck of 0.5.0 branding ZIP (2026-12-01)

- ZIP integrity: passed.
- JavaScript unit tests: 87/87 passed using Node 22.16.0.
- JavaScript syntax: all six bundled app scripts passed `node --check`.
- Browser regression: not completed in this execution environment. Playwright's bundled
  Chromium was absent; using system Chromium then hit `ERR_BLOCKED_BY_ADMINISTRATOR` on both
  the app's custom HTTPS origin and a localhost test origin. The GitHub Actions workflow now
  installs Playwright Chromium and runs this suite in CI.
- Android Gradle build: not completed. The `gradlew` file in the received ZIP lacked its
  executable bit; this was corrected in the updated ZIP. The wrapper then attempted to fetch
  Gradle 8.11.1 but DNS resolution for `services.gradle.org` failed. No APK is claimed.
- Kotlin/JUnit tests: not rerun here because the Gradle distribution and its bundled JUnit
  libraries were unavailable. CI runs them through the Android Gradle plugin.
