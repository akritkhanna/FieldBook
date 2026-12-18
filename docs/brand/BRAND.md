# FieldBook brand

The mark is a notebook page with a map pin: a field agent's logbook for shop visits.

## Files

| File | Use |
|---|---|
| `fieldbook-logo-horizontal.svg` | Main lockup (mark + wordmark), e.g. README header |
| `fieldbook-logo-stacked.svg` | Mark above the wordmark, for square spaces |
| `fieldbook-mark.svg` | Mark only; source for the app icons |
| `fieldbook-logo-horizontal-mono.svg` | Single-colour lockup (Ink) |
| `fieldbook-mark-mono.svg` | Single-colour mark; source for the Android themed icon |

The wordmark is set in Space Grotesk and already converted to outlines, so no font is needed.

## Colours

| Name | Hex | Role |
|---|---|---|
| Field Green | `#15603E` | Primary: icon background, wordmark "Book" |
| Pin Amber | `#F2A93B` | Accent: the pin's dot |
| Paper | `#FAFAF7` | Light surface: the page |
| Ink | `#1B2A22` | Text and mono version |

The page spine and rule in the mark use a light green tint, `#CFE3D7`.

## Where it's used in the app

- Android launcher icon: `androidApp/src/main/res/` (adaptive vector icon, themed monochrome layer, PNG fallbacks for API 24–25)
- iOS app icon and accent colour: `iosApp/iosApp/Assets.xcassets/`
- In-app colours: `FieldBookTheme` in `shared/.../theme/Theme.kt` (Material 3 colour scheme built from the colours above)
