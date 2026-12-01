> Notes written for 0.2.0. 0.3.0 did not re-inspect any reference repository and copied no code from one.

# Reference repository review — YouTube-Platform

Repository: https://github.com/onkar-karale/YouTube-Platform

## What was inspected

The repository README, package manifest, application router, header, home container, video container, search bar, category list, search results, explore screen, watch screen, related-video component, and API constants were inspected through GitHub.

The project is a React 18 + Vite + Redux Toolkit + Tailwind CSS web application. It demonstrates UI patterns including debounced search suggestions, suggestion caching, category chips, loading shimmer states, lazy-loaded watch page, and related-video layouts.

## Reuse decision

No `LICENSE` file was found at the repository root during this review. Therefore, do not copy, vendor, or adapt its source code into AY+ VidPlay unless the repository owner provides a licence or explicit permission. Use it as a design/feature reference only.

## Findings worth carrying forward as independent implementations

- Debounce search requests and cancel stale requests.
- Cache recent search suggestions with bounded size and expiry.
- Use loading placeholders only while a real request is pending; do not replace request completion with fixed artificial timers.
- Provide horizontal category filters and clear selected-state feedback.
- Lazy-load non-critical screens and paginate results.
- Keep video player layout responsive and show related content alongside it on wide screens.

## Findings not to copy blindly

- The reference uses a third-party proxy service for YouTube search suggestions. AY+ VidPlay should not route search terms through an unrelated proxy without a privacy and reliability review.
- The reference exposes its YouTube Data API key in the client bundle. AY+ VidPlay may use a user-configured, appropriately restricted API key for public Data API requests, but must explain that client-side keys are visible and must never contain private credentials.
- The reference has no verified licence in the inspected root.
- Its current UI and API implementation are not evidence of a complete Android app or official playback compliance.

## AY+ VidPlay product constraints remain unchanged

- Android app; login-free; no Google OAuth or account system.
- Official YouTube IFrame Player API for playback.
- YouTube Data API v3 for supported public metadata.
- Local-only followed channels, saved items, history, and preferences.
- Shorts Zero is always on and applies to AY+ VidPlay screens only.
- No YouTube advertisement circumvention, unofficial stream extraction, offline downloads, or background playback.


## Adopted in 0.2.0

Implemented independently: optional local channel-affinity ranking, pause/reset controls, Incognito suppression of history/learning, accent themes, OLED black and compact cards. These are ideas, not copied source code. No GPL implementation files were imported.
