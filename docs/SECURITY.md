# Security and privacy

## In place (code present; Android parts not run on a device)
- No JavaScript bridge (`addJavascriptInterface` is not used).
- Navigation: only `https://com.yadavjii.vidplus/assets/www/` loads as a page. Other web links leave the
  app, and only after a tap. `javascript:`, `file:`, `content:`, `intent:`, `data:` are blocked.
- Shared text and link intents are parsed; only a pattern-checked route reaches the page.
- File and content access off, mixed content blocked, cleartext off, geolocation off, no new
  windows, third-party cookies off, `allowBackup=false`.
- WebView debugging only in debuggable builds. Renderer crash is handled.
- Content Security Policy: fonts from the app only; scripts from the app and `www.youtube.com`; connections to
  `www.googleapis.com`; frames from `www.youtube.com`.
- API text is HTML-escaped. Imported backups are rebuilt from known fields.
- Backup export omits the API key. No analytics, no third-party fonts or SDKs.
- Playback is paused when the app leaves the screen.
- A privacy notice must be accepted before any request to YouTube.
- Saved video details older than 30 days are refreshed or deleted at launch; expired cached
  responses are removed.

## Risks that remain
- The API key sits unencrypted in WebView storage and travels in request URLs. Anyone with the
  device data can read it. Restrict it to YouTube Data API v3 and set a quota. An Android-app key
  restriction does not apply to requests made by web code; test an HTTP referrer restriction for
  `https://com.yadavjii.vidplus/*` before relying on it.
- Local history is unencrypted.
- The YouTube player script runs with the page's privileges, including access to local storage.
- Google receives API requests and player traffic. Incognito only stops local saving.
- Third-party cookies are off (0.2.0 had them on). Confirm playback on devices.

## Policy points needing a decision
See `KNOWN_LIMITATIONS.md`, "Decisions for the owner".
