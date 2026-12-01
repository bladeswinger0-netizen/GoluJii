> Updated for 0.3.0: Shorts Zero replaces the earlier Shorts switch. The app is still a WebView app.

# AY+ VidPlay — Native Android migration roadmap

## Current implementation truth

Release 0.3.0 remains a native Android Activity hosting the bundled web application in Android WebView. The screens and local profile logic are HTML/CSS/JavaScript; this milestone does **not** claim to be a Jetpack Compose app. Keeping the current app runnable is safer than replacing it with an unverified native rewrite.

## Target architecture (clean-room implementation)

- **Presentation:** Jetpack Compose + Material 3, screen-level state holders, lifecycle-aware StateFlow collection.
- **Domain:** small use cases for search, feed loading, local library, privacy controls and preference ranking.
- **Data:** repository interfaces; YouTube Data API v3 adapter for public metadata; official YouTube IFrame Player remains the playback surface until a separately documented, policy-compliant official playback option exists.
- **Local persistence:** Room for history/library/profile signals; DataStore for settings. Guest-only; no account table, OAuth, Google Sign-In, or backend identity.
- **Networking:** OkHttp/Retrofit or a similarly maintained HTTP client, bounded response cache, cancellation, explicit quota/error states. Keep API keys out of source control and release APKs; explain client-key exposure and Google Cloud restrictions.
- **Dependency injection:** Hilt or a smaller manual composition root. Avoid adding infrastructure before there are native screens that need it.
- **Quality:** repository/unit tests, Compose UI tests, WebView compatibility tests during coexistence, reproducible Gradle builds and release signing outside this repository.

## Migration sequence

1. Establish build reproducibility and a documented Android SDK/JDK/Gradle matrix. Add a Gradle wrapper from a verified distribution when the build environment is available.
2. Extract contracts for settings, local library and feed data; write tests before moving UI.
3. Move settings and local library to Compose + DataStore/Room while retaining the WebView player.
4. Move Home, Explore, Search and channel surfaces one at a time; keep API behaviour and Shorts Zero rules identical.
5. Move privacy controls and local ranking to a tested repository/use-case layer.
6. Validate official IFrame playback, fullscreen, back navigation, rotation, accessibility and low-memory behavior on real Android devices.
7. Remove WebView UI only after feature parity and device validation; do not remove the official player WebView merely to satisfy a native-architecture goal.

## Non-negotiable product constraints

- No login, registration, OAuth, Google account dependency, user backend or cloud profile.
- Public metadata through supported YouTube Data API v3 calls; video playback through the official YouTube IFrame Player.
- No stream extraction, ad blocking/bypass, third-party download feature, or fabricated offline/background playback. YouTube-served ads may appear in the official player.
- Local recommendations must be explainable, optional, resettable, pausable and disabled from learning while Incognito is enabled.
- Do not copy GPL-3.0 implementation code from PlayTube or LitePipe into this project unless the project intentionally adopts and satisfies the applicable GPL obligations. Reimplement architectural ideas independently.

## Reference-repository lessons

PlayTube is the strongest architecture reference (Compose, MVVM, repositories, Room/DataStore, coroutines/StateFlow). LitePipe is useful for interaction ideas only; its stream-extraction approach is not part of AY+ VidPlay. YouMod is a customization reference. Dopamine's code licence was not verified in the review, and the DaggerOrbit and rabbitwolfpony677 repositories were not sufficiently inspectable to adopt code.
