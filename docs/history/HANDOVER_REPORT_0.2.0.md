# Handover report — Golu YT+ (integrated milestone 2)

## Status
The supplied PWA has been integrated into an Android WebView project and received the search/discovery/player/audit milestone. The browser test suite is maintained in `tests/run.py` and uses mocked API responses. In this execution environment Chromium navigation is blocked by an administrator policy, so the browser suite could not be completed here. JavaScript syntax checks and focused Node-based API logic checks passed.

Not yet verified: real YouTube API responses and real video playback (needs a key and open internet), and installing on a physical phone.

## Layout
| File | Job |
|---|---|
| index.html, styles.css | Shell and look |
| js/data.js | Made-up demo catalogue |
| js/store.js | Saved state (localStorage) |
| js/api.js | YouTube API, demo fallback, Shorts rule, link parser |
| js/app.js | Routes, pages, player, actions |
| sw.js, manifest.webmanifest, icons/ | Install support |
| tools/build_preview.py | One-file demo preview |
| tests/run.py | Browser tests |

## Decisions
- Official embed player only; no ad blocking or stream extraction.
- Own name, mark and colours.
- Shorts are detected by the selected duration threshold, #shorts title tagging, or a shared /shorts/ link. The Data API has no definitive Shorts flag.
- The preview is demo only, because it cannot reach YouTube.

## Integrated milestone 2
- Local recent-search suggestions and persistent recent-search history. Suggestions use local history and known topics; typing does not spend YouTube API quota.
- Explore page with category shelves and See more actions.
- Persistent, bounded public-response cache with in-flight request deduplication and API-key-change invalidation.
- Fullscreen action for the official embedded player; Shorts feed avoids unnecessary iframe remounts.
- Fixed the duration threshold preference so it is now applied by Shorts classification.
- Added browser regression checks for Explore and search suggestions.

## Notes for the next change
The service-worker shell cache was bumped to `goluyt-v2`. Bump it again whenever cached shell assets change.
