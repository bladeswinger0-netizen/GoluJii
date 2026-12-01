# Validation status

## Inspected
- Source ZIP contains a plain HTML/CSS/JavaScript PWA, not a native Android project.
- The supplied README describes local browser hosting and YouTube Data API key setup.
- No OAuth/login implementation was found in the supplied feature description; local lists are device-only.
- Supplied handover report says browser tests mock YouTube API responses and real playback is unverified.

## Changes in this Android checkpoint
- Added a native Android Activity hosting the packaged web app through `WebViewAssetLoader`.
- Added Android INTERNET permission.
- Set Shorts default to OFF.
- At this checkpoint, the duration preference was not yet applied; this was corrected in integrated milestone 2 below.

## Not verified
- Android Gradle build (no Android SDK/Gradle installation in the execution environment).
- Device installation.
- Real YouTube Data API responses.
- Real embedded playback and fullscreen on a physical Android device.
- Android back-stack and lifecycle behavior across a range of devices.

Do not describe this checkpoint as release-ready until these tests pass.


## Additional Android WebView hardening
- Fixed navigation handling so cross-origin sub-frame requests (including the official YouTube player iframe) stay inside WebView. Only top-level HTTP(S) navigation is handed to an external app/browser.
- Added WebView pause/resume lifecycle forwarding.
- Aligned the static Shorts switch accessibility state with the required OFF-by-default preference.

## Test execution attempt
- Browser-suite execution was attempted again in integrated milestone 2. System Chromium is present, but the execution environment blocks navigation with `ERR_BLOCKED_BY_ADMINISTRATOR`; this is not a passing test.
- Android Gradle build remains unverified because Gradle and Android SDK are not installed in this environment.


## Integrated milestone 2 — items 1–4
- Search: added on-device recent-search history and topic suggestions. Typing does not call the YouTube API.
- Caching: added a 24-entry persistent cache for public API responses, a 10-minute TTL, duplicate in-flight request reuse, and API-key-change invalidation. Cached data contains public API responses only; API keys are not written into cache keys in plaintext.
- Discovery: added Explore with category shelves and See more navigation; category chips remain available on Home.
- Player: added an app-level fullscreen action around the official YouTube IFrame player; prevented repeated Shorts iframe remounting on unchanged visibility notifications.
- Audit: applied the existing 1/3-minute Shorts setting to classification; audited all `data-act` handlers (comments is asynchronous; demo play is bound directly by the demo-player controller); changed the YouTube external link to use the WebView's main-frame external handoff.
- Updated service-worker cache version to `goluyt-v2`.

## Checks actually run for milestone 2
- `node --check` passed for `js/api.js`, `js/app.js`, and `js/store.js`.
- Focused Node tests passed for duration-based Shorts classification, Shorts/youtu.be link parsing, API response-cache reuse, and cache invalidation.
- `unzip -t` passed on the final package.
- Playwright browser suite was attempted with the system Chromium binary; navigation to both localhost and file URLs returned `ERR_BLOCKED_BY_ADMINISTRATOR`. The suite is therefore **not verified** in this environment.
- Android Gradle build and physical-device playback/fullscreen remain unverified; no Android SDK/Gradle installation is available here.


## 0.2.0 local personalization and appearance milestone

- Added optional on-device channel-affinity ranking for the existing Home and Search results. It only reorders results already returned by the YouTube API/demo source; it does not create recommendations or send behavioral data to a server.
- Signals are based on video opens, likes, Watch later saves and channel subscriptions. Signals are bounded to 300 channel records and scores are capped.
- Added Personalization on/off, Pause learning, Incognito (clears local watch/search history and suppresses history/learning writes), and Reset learned preferences.
- Added accent colour, OLED-black appearance and compact video-card settings.
- Settings and signals are stored locally in browser/WebView localStorage. They are not encrypted, cloud-synced, or backed by Room/DataStore yet.
- Automated browser suite is present, but in this execution environment Chromium navigation was blocked by the runtime policy (`ERR_BLOCKED_BY_ADMINISTRATOR`), so the browser suite could not be completed. JavaScript syntax checks pass. Android Gradle build/APK/device playback remain unverified.
