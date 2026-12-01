# Known limitations and unresolved issues

## Not verified
- The Android build, lint, install and every device behaviour.
- Real API responses, including whether `player.embedWidth/Height` classifies Shorts as expected.
- Real playback, player errors, the Referer requirement, key restrictions.

## Shorts Zero
- A Short with no shape reported and no hashtag will appear. Official Artist Channel dates are not
  detected. A square or vertical video up to 180 s is hidden even if its owner thinks of it as normal.
- The player iframe can show Shorts suggestions that the app cannot remove. Without an API key, a
  suggestion tapped there cannot be classified.
- Channel playlists are judged by title.
- A page that is mostly Shorts may be thin. Lists other than search look ahead up to two pages.

## Product
- WebView app, not native Compose. No Room or DataStore.
- Followed channels load 20 at a time; each group is sorted by date separately.
- Related videos come from the channel and the popular chart.
- Only the Android share sheet and enabled link handling open external links.
- No sync, upload, commenting, downloads or background playback.
- 0.2.0 local data is not carried across (new origin). Use Copy backup in 0.2.0 first.
- Interface is English only.

## Decisions for the owner
1. **App name.** "AY+ VidPlay" does not use "YouTube", "YT" or "Tube", which YouTube's branding
   guidelines concern. No trademark or app store name search has been done.
2. **Shared Shorts links** play in the normal player, as the directive asks. Blocking them instead
   is a small change in `app.js` (`shortLinks`).
3. **Privacy notice.** The app shows a draft notice that must be accepted before use. Review it,
   add your contact details, publish it where your store listing needs it, and have it checked.
4. **Stored API data.** Details older than 30 days are refreshed, or deleted if they cannot be
   checked, when the app opens. An app left open longer is refreshed at its next launch. Without a
   key or offline, old entries show as "Saved video" until a later launch can refresh them.
5. **Filtering and ranking.** Hiding Shorts and optionally reordering results changes how YouTube
   results appear. The policy restricts modifying search results; get this reviewed.
6. Choose a project licence, signing key and final application ID.
