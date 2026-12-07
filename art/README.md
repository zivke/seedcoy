<!--
SPDX-License-Identifier: GPL-3.0-or-later
Copyright (C) 2026 zivke
-->

# Icon: the masked coin

One design, drawn in a 100-unit box, in five places. Change it in all of them together.

| File | Use |
|------|-----|
| `icon-master.svg` | Source. Full-bleed 108-unit square, coin at 88 %. |
| `icon-monochrome.svg` | Source of the themed (one-colour) variant: coin as a ring, symbol stopping short of the mask. |
| `play-store-512.png` | Google Play listing, from `icon-master.svg`. |
| `../iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png` | iOS app icon (no transparency), from `icon-master.svg`. |
| `../androidApp/src/main/res/drawable/ic_launcher_{foreground,monochrome}.xml` | Android adaptive icon, as vectors; coin at 74.8 %, filling the 66dp safe zone. Background `@color/ic_launcher_background`. |
| `../shared/src/commonMain/kotlin/rs/zivke/seedcoy/CoinIcon.kt` | The logo on the app's start screen. |

Colours: coin `#F7931A`, mask `#1B2A5C`, symbol white, background `#1E222B`.

Re-render the PNGs:

```bash
rsvg-convert -w 1024 -h 1024 art/icon-master.svg | convert png:- -background '#1E222B' -alpha remove -alpha off -strip \
  PNG24:iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png
rsvg-convert -w 512 -h 512 art/icon-master.svg | convert png:- -background '#1E222B' -alpha remove -alpha off -strip \
  PNG24:art/play-store-512.png
```

The coin symbol is Bitcoin's (public domain). Seedcoy works with any BIP39 phrase, not only Bitcoin's.
