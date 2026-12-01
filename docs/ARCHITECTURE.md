# Architecture

## Layers
```
MainActivity.kt            WebView host: asset loading, fullscreen, insets, intents, lifecycle
 ├─ web/NavigationPolicy   allow / external / block for every navigation   (pure Kotlin)
 └─ shortszero/ShortsZeroLinks   link parsing and Shorts conversion        (pure Kotlin)

assets/www
 ├─ js/shorts-zero.js      classification, filtering, links, DOM guard     (no dependencies)
 ├─ js/data.js             made-up demo catalogue
 ├─ js/store.js            local state, validation, backup
├─ js/art.js              artwork for entries without a thumbnail (see DESIGN.md)
├─ fonts/                 DM Sans (WOFF) and its licence
 ├─ js/api.js              Data API v3, cache, demo fallback; returns filtered lists
 └─ js/app.js              hash routes, screens, official player, actions
```
Scripts load in that order and share globals. There is no build step.

## Data flow
`app.js` asks `Api` → `Api` calls googleapis (or demo data) → each video is converted once and
classified while description and tags are available → Shorts are removed → `app.js` renders.

## Origin
The web app is served from `https://com.yadavjii.vidplus/assets/www/` by `WebViewAssetLoader`.
YouTube asks WebView apps to identify themselves with the application ID as the Referer domain.
Changing the host moves local storage: data saved under the 0.2.0 address
(`appassets.androidplatform.net`) is not visible to 0.3.x, which also has a new application ID
and therefore installs as a separate app.

## Routes
`#home #explore #search-Q #watch-ID #channel-ID #ytlist-ID #playlist-ID #subs #library #prefs`,
plus `#open-ID` and `#openshort-ID` for links the person opens. `#shorts…` redirects.

## Native ↔ page
No JavaScript bridge. Native code runs two statements only: pause (`AppHost.pause()`) and setting
`location.hash` to a route matched by a strict pattern.

## Storage
On launch, `Api.refreshSaved` refreshes saved details older than 30 days.
`localStorage`: `yadavjiivid.v1` (profile) and `yadavjiivid.public-cache.v1` (24 API responses, 10 minutes).
Room/DataStore and Compose are not used; see `NATIVE_MIGRATION_ROADMAP.md`.
