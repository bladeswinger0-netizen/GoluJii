# AY+ VidPlay for Android — 0.5.0

A login-free, local-first YouTube client. The Android app is a WebView host around a bundled web app,
using the YouTube Data API v3 for public data and the official IFrame player for playback.

**Status: not release-ready.** The web app and the Android-free Kotlin are tested. The Android app
itself has never been compiled or run. See `docs/TEST_RESULTS.md` and `docs/KNOWN_LIMITATIONS.md`.

## Product rules
- No login, registration, Google Sign-In, OAuth or accounts.
- Shorts Zero is always on (`docs/SHORTS_ZERO.md`).
- No ad blocking, stream extraction, downloading or background playback. YouTube may show ads.
- No advertisements in AY+ VidPlay's own screens.
- History, saved videos, playlists, followed channels and settings stay on the device.

## Features
Home, Explore, search with filters, watch page with suggestions, comments with replies and paging,
channel videos and playlists, YouTube playlist pages, local playlists, followed channels, history,
watch later, likes, resume playback, share-into-app, optional on-device ranking, Incognito, themes,
backup and restore, privacy notice, 30-day refresh of saved details. Without an API key it shows made-up sample videos.

## Start here
| Task | Where |
|---|---|
| Build and install | `docs/BUILD.md` |
| Run the tests | `tools/run_tests.sh` |
| How it fits together | `docs/ARCHITECTURE.md` |
| Security | `docs/SECURITY.md` |
| Licences | `docs/DEPENDENCIES.md` |
| What changed and the review report | `docs/FINAL_REPORT.md` |
| Next work | `NEXT_STEPS.md`, `HANDOVER_REPORT.md` |

## API key
Create a key in Google Cloud Console with **YouTube Data API v3** enabled, then paste it in
Settings. Never put it in the source. Google lists a separate allowance of 100 search calls a day.

Not affiliated with YouTube or Google.
