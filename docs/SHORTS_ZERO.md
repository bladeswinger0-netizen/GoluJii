# Shorts Zero

Written from the engineering directive. The separate Blueprint and Shorts Zero specification it
mentions were not attached, so check this against them.

## Classification (`ShortsZero.isShort`)
The Data API has no "is a Short" field. Rules, in order:
1. An earlier stored decision (`isShort`) wins.
2. Live or upcoming: not a Short.
3. Longer than 180 s: not a Short.
4. Published before 15 Oct 2024 and longer than 60 s: not a Short.
5. Shape known and duration known: Short only if square or vertical.
6. Otherwise: Short only with a `#short`/`#shorts` hashtag in title, description or tags.

A short duration alone never hides a video. Rules 3 to 5 follow YouTube Help article 15424877.
Official Artist Channels use a later date (8 Dec 2025), which the app cannot detect.
Shape comes from `player.embedWidth/Height`, returned by `videos.list` when `maxHeight` is sent and
the aspect ratio is known.

## Coverage
| Surface | How | Tested with stand-ins |
|---|---|---|
| Home, Explore | filtered in `api.js` | yes |
| Search | filtered in `api.js` | yes |
| Followed channels | filtered in `api.js` | yes |
| Watch suggestions | filtered in `api.js` | yes |
| Channel videos | filtered in `api.js` | yes |
| Channel playlists | playlists titled "Shorts" or tagged #shorts removed | yes |
| YouTube playlist pages | filtered in `api.js` | yes |
| History, saved, local playlists | filtered on display | yes |
| Direct route to a Short | blocked | yes |
| `#shorts` routes, Shorts feed, tab, switch | removed / redirected | yes |
| Shared or pasted Shorts link | plays as a normal watch page, never saved to history | yes |
| Suggestion tapped inside the player | stopped and re-checked (needs API key) | stand-in player |
| End screen | player returns to thumbnail | stand-in player |
| Shorts URLs leaving the app | rewritten to watch URLs; Shorts frames blocked | Kotlin unit tests |
| Phone and desktop widths | same browser suite at both | yes |

YouTube's own mobile and desktop pages are never loaded, so there are no YouTube selectors.

## DOM guard
A second line of defence on the app's own container: a `MutationObserver` batches added or changed
nodes (50 ms), removes `data-short="true"` nodes and `#shorts` links, and rewrites Shorts URLs.
It does not poll, is idempotent and never matches on text, so comments are untouched.

## Cannot be filtered
Anything YouTube draws inside its player iframe (pause or in-video suggestions) and the YouTube app
or website after "Open on YouTube".

## Regression suite
`web-tests/unit/shorts-zero.test.js`, `web-tests/unit/api.test.js`, the Shorts checks in
`web-tests/browser/run.py`, the two Kotlin test classes, and `shared/link-cases.tsv` (used by both
languages). With the classifier deliberately disabled, 13 unit tests and 24 browser checks failed
(measured before the last review fixes added more tests).
