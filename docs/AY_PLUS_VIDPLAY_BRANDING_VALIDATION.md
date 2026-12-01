# AY+ VidPlay — 0.5.0 branding pass

Date: 2026-12-01

## Changes made
- Updated the Android launcher label to `AY+ VidPlay`.
- Updated the web document title, header brand, accessible home label and logo initial.
- Updated the About text, README, selected documentation and CI artifact name.
- Renamed the Gradle root project display name to `AY-Plus-VidPlay`.
- Added `docs/BRAND_MIGRATION_AY_PLUS_VIDPLAY.md` documenting the migration.

## Compatibility preserved intentionally
- Android application ID and Kotlin namespace remain `com.yadavjii.vidplus`.
- Kotlin source package paths remain unchanged.
- Existing local-storage keys and data schema remain unchanged.
- `versionCode` and `versionName` remain 7 / 0.5.0. This is not yet a verified release.

This avoids treating a display-name change as an app identity/data migration. A package ID change
would require separate planning and upgrade-path testing.

## Checks run after edits
- JavaScript syntax: 6/6 files passed (`node --check`).
- JavaScript unit tests: 87 passed, 0 failed.
- Android XML well-formedness: 4/4 files passed.

## Not verified
- Android Gradle build / APK generation: not run; no system Gradle or Android SDK build was
  available in this workspace. The previous handover records the wrapper download failure.
- Kotlin/Gradle unit tests, Android lint, emulator/device testing and real YouTube playback:
  not run in this pass.
- GitHub Actions workflow has not been triggered from this workspace.

Status remains **not release-verified**.
