# App icon (AY+ VidPlay)

Adaptive icon: marigold play gem + "+" on an indigo-night field, matching the "Marigold night" palette in DESIGN.md.

- `mipmap-anydpi-v26/ic_launcher(.round).xml` — adaptive icon (Android 8+), with a `<monochrome>` layer for Android 13+ themed icons.
- `mipmap-*dpi/ic_launcher_{background,foreground,monochrome}.png` — 108dp layers. Foreground artwork sits inside the 66dp safe zone.
- `mipmap-*dpi/ic_launcher(.round).png` — legacy icons for Android 7 (minSdk 24).
- Manifest uses `@mipmap/ic_launcher` and `@mipmap/ic_launcher_round`. The old `drawable-nodpi/ic_launcher.png` was removed.
- Source SVGs and the generator script are in the separate icon pack; the Play Store 512 px icon is there too.

Not yet checked on a device/emulator (no Android build was possible in the authoring environment). See BUILD.md step 1.
