# How Zerkalo draws app icons

Zerkalo shows every app icon in a framed tile, tinted in the theme's colour (yellow in Signal, green in Ghost Terminal). This page explains how each kind of icon is turned into a tinted tile, the check that runs on every result, what happens when the check fails, how to fix one icon by hand, and how to add a new case with a test.

The code is in `services/icons`: `transformations/IconGlyph.kt` reads the icon and runs the check, `transformations/ForceThemedIconTransformation.kt` turns the result into a tile, and `IconCheck.kt` keeps what was decided for the icon check in Settings.

## Why icons need any of this

Tinting paints every pixel of the icon that isn't see-through in one colour. That works for an icon that is just a shape on transparency, like a white logo. It fails for a logo drawn on a plate of its own (a white square, a coloured circle): the plate is opaque too, so the whole tile fills with colour and the logo disappears. That's the "solid yellow block" some apps had in v1.

Android has an answer for this, the monochrome layer of an adaptive icon, but many apps don't ship one.

## Each kind of icon

| The icon | How it's drawn |
|---|---|
| Adaptive icon with a monochrome layer | Android's own monochrome layer, tinted. No check needed. |
| Adaptive, no monochrome, logo on transparency | The logo's shape, tinted ("tinted shape"). |
| Adaptive, no monochrome, logo on its own plate | The plate is found and dropped, the logo is tinted ("mark off its plate"). |
| Adaptive, a photo or gradient filling it | Light parts tinted, dark parts left out ("duotone"). If it has no light and dark to split, its own colours. |
| Old-style PNG on transparency | Like a logo on transparency. |
| Old-style PNG on a white or coloured plate | Like a logo on its own plate. |
| Old-style PNG, full-bleed (no transparency at all) | The colour round its edge is taken as the plate; if the edge isn't one colour, a duotone. |
| White on white, dark on dark | Caught by the check (too full, or too faint), see below. |
| Very thin line marks | Kept as they are: the "too empty" limit is low (1.2% of the tile). |
| A one-colour shape smaller than the tile (a camera body with a lens) | The shape is the mark, not a plate: tinted shape or duotone. |
| Icons from an icon pack | Drawn as the pack draws them; with tinting on they go through the same check. |
| Work-profile apps | The briefcase badge is drawn on the tile on its own; the check looks at the icon only. |
| Apps without an icon | Android hands every launcher its default icon, which goes through the check like any other. |
| Samsung (One UI) | Zerkalo gets the icons the system hands every launcher. One UI may already have put an old-style icon on a plate of its own; that plate is found like any other. |

## Reading the icon

The icon's picture is drawn at 192 by 192 pixels and read pixel by pixel. An adaptive icon's foreground is drawn 1.5 times the size of the tile, so only its middle two thirds show; an old-style icon shows whole. Every measure below is taken over the part that shows.

- **The shape:** pixels at least half opaque (alpha 128 and up).
- **Its edge:** shape pixels next to a see-through pixel or the picture's border.
- **A plate:** at least 70% of the edge is one colour (within a colour distance of 40 out of 441), and the area in that colour spans at least 75% of the visible side. Smaller one-colour shapes are the mark, not a plate.
- **The mark on a plate:** every pixel is weighed by how far its colour is from the plate's, ramping from 40 (plate) to 100 (mark). A two pixel band inside the plate's edge is left out, so its anti-aliased rim doesn't show as an outline.
  - Under 1% of the shape differs from the plate: the plate is the whole icon, tint its shape.
  - Up to 80%: tint the mark alone, cropped and centred at half the tile.
  - More: the "plate" is only a thin frame round a picture, so it's read as a picture.
- **A plate on a plate:** when the mark itself has a one-colour edge spanning most of it (a badge inside a ring), that inner plate is dropped too, by the same rules.
- **No plate:** a shape that is one colour all through is the mark; so is a shape filling less than 70% of its box. Anything else is a picture.
- **A picture (duotone):** the shape's brightness from its 5th to its 95th percentile is stretched to "nothing" to "full colour". If that range is under 0.12, there is nothing to split.

## The check on every result

Whatever the reading picked is checked before it's used:

| Look | Fails when |
|---|---|
| Tinted shape | It covers more than 72% of the visible tile (a block), or less than 1.2% (nothing). |
| Mark off its plate | It fills more than 70% of its own square (a smaller block), or less than 1.2%. |
| Duotone | It has no light and dark to split, or covers more than 86% of the tile, or less than 1.2%. |
| Own colours | Fewer than 25% of its pixels reach a contrast ratio of 1.6 (as WCAG counts it) against what's behind them: the icon's own background, or the dark tile (relative luminance 0.03) when it has none. An icon that covers the whole tile brings its own background and always passes. |
| First letter | Never fails. |

## Fallbacks

When a look fails, the next one is tried, in this order:

1. what the reading picked (tinted shape, mark off its plate, or duotone),
2. the app's own colours, in the frame,
3. a duotone,
4. the app's first letter, in the theme's colour.

A tile is never blank and never a solid block. The check runs once per icon; the icon and the result are kept in the icon cache, and run again when the app is updated or the icon settings change. The theme's colour is applied when the tile is drawn, so a theme change doesn't need a new check.

## Fixing an icon by hand

Two ways:

- **Settings > Appearance > Icon check** lists every app whose icon needed a fallback, and every app whose mark was taken off its plate, each with its tile as drawn and why. Pick, per app: **Auto** (the check decides), **Tinted** (tint it whatever the check says), **Own colours**, **Letter**, or **Icon pack** (any installed pack's icon for that app). The pick is kept in settings and in backups.
- **Long press the app > Customize > the icon** has the same choices and more (Kvaesitso's icon picker).

The same screen can save a sheet of every app's tile as one PNG in `Downloads/Zerkalo/`, to look over all of a phone's icons at once (`adb pull /sdcard/Download/Zerkalo/` gets it off the phone).

## Adding a case

1. Draw the case as a synthetic icon in `services/icons/src/test/.../IconGlyphTest.kt`: a few shapes in plain colours that copy what the real icon does (a logo on a rounded white square, a disc with a mark on it). Never put a real app's icon in the repo: logos belong to their owners.
2. Say what it should come out as: `IconGlyph.choose(pixels, size, size, visible, backdrop)` returns the look and the looks it dropped, with why.
3. Change the reading or a threshold in `IconGlyph.kt` until it passes, and run all the tests: `gradlew :services:icons:testDebugUnitTest`.
4. To see a change on many real icons at once, point `IconSheetRun` at a folder of PNGs kept outside the repo. It draws each icon as it is, as v1 drew it and as it's drawn now, and counts the looks and fallbacks:

   ```
   ZERKALO_ICON_DIR=<folder of PNGs> ZERKALO_ICON_OUT=<folder> gradlew :services:icons:testDebugUnitTest --tests "*IconSheetRun*"
   ```

   F-Droid's repository icons are a good free set to try it on. Some of them are WebP files named `.png`, which Java can't read: convert those to real PNGs first.
