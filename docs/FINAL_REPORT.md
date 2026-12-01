# Final report — AY+ VidPlay 0.5.0

## Changed in 0.5.0
Visual redesign (`docs/DESIGN.md`): new colours, bundled font, floating dock, feature video on Home,
original demo artwork, loading placeholders, page headings, new app icon and system bar colour.
Font loading added to the Content Security Policy. App behaviour is otherwise unchanged. Checked in
Chromium only, not on an Android device. Not independently reviewed.

## Added in 0.4.0
Privacy notice that must be accepted first; refresh or deletion of saved details older than 30 days;
removal of expired cached responses; all followed channels reachable (was 20).

0.3.1 and 0.3.2 only rename the app, first from "Golu YT+" to "YadavJii Tube+" and then to
"AY+ VidPlay" (screen name, icon letter, application ID `com.yadavjii.vidplus`, Kotlin packages,
storage keys). No features changed. The numbered sections cover 0.3.0 onwards, updated for 0.4.0. Files in
`docs/history/` keep the original name.

Only the 0.2.0 project ZIP was received. The Master Engineering Blueprint and the Shorts Zero
specification were not attached; the written directive was used.

## 1. What existed before
A WebView activity hosting a plain web app: Home, Explore, search, watch, comments (first page),
channels, local lists, optional ranking, Incognito, themes, and a Shorts switch (off by default)
that classified by duration. No Gradle wrapper, no icon, no Kotlin tests. Never built.

## 2. Changed
- Shorts handling: duration threshold replaced by Shorts Zero classification.
- App origin to `https://com.yadavjii.vidplus` (YouTube's Referer rule).
- Fullscreen button moved off the player (overlays are not allowed).
- Android host: own fullscreen container, system bar and keyboard padding, strict navigation,
  renderer-crash handling, pause on leaving, safer settings, third-party cookies off.
- Bugs fixed: Incognito did not clear saved searches on reload and still cached responses;
  imported data was barely validated; unavailable category charts showed a raw error; suggestions could not be dismissed
  with Escape; Java/Kotlin target versions were not aligned (expected build failure, unconfirmed);
  edge-to-edge overlap on Android 15 (expected, unconfirmed); view counts were stored indefinitely.

## 3. Added
Shorts Zero (JavaScript and Kotlin), local playlists, search filters and resume (these three come
from an earlier checkpoint missing from 0.2.0), YouTube and channel playlists, comment paging and
replies, share-sheet and link intents, player error messages, Content Security Policy, legal links,
app icon, night theme, Gradle wrapper, three test suites, documentation.

## 4. Removed
Shorts feed, tab, shelf, switch and duration setting; sample Shorts; Google Fonts; service worker,
web manifest and web icons; tests, tools, notes and compiled Python files from the APK assets.

## 5. Incomplete
Android build and all device checks; native Compose/Room migration; Hindi interface; owner review of
the privacy notice. Full list: KNOWN_LIMITATIONS.md.

## 6. Tests that passed
87 JavaScript unit, 10 Kotlin JUnit, 174 browser checks.

## 7. Tests not run
Gradle tests, lint, APK, emulator, device, real YouTube API and playback.

## 8. Android build
**Did not succeed** (dependencies could not be downloaded). Compile errors may exist.

## 9. ZIP contents
See ZIP_CONTENTS.txt.

## 10. Risks needing a human decision
Name availability; privacy notice wording; filtering and reordering of results;
shared Shorts playback; third-party cookies off; API key exposure; licence and signing.
Shorts detection is a best estimate. Details: KNOWN_LIMITATIONS.md and SECURITY.md.
