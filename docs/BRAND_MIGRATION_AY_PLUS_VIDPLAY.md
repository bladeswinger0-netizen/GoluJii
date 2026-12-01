# AY+ VidPlay — brand migration note

The user-facing product name is **AY+ VidPlay**.

Updated in this pass:
- Android launcher label (`app_name`)
- Web app title and home brand
- About/privacy text and README
- Gradle root project display name
- CI workflow/artifact display name
- Relevant user-facing documentation

Compatibility deliberately preserved:
- Android `applicationId` and Kotlin namespace: `com.yadavjii.vidplus`
- Kotlin package paths
- Local-storage keys (`yadavjiivid.v1`, `yadavjiivid.public-cache.v1`)
- Existing app data format and versionCode/versionName

Changing the application ID or storage keys during a display-name change would risk breaking
existing installs or losing local history and saved items. A package migration should be a
separate, explicitly planned release with a tested data migration.

This is a branding update to the existing 0.5.0 codebase, **not** a new verified release.
