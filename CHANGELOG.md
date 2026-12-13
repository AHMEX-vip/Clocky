# Changelog

All notable updates to **OneClock Studio** are documented in this file.

## [v2.0] - 2026-12-13

### Added
- **Clock Color & Flow Studio**: Added `Single`, `Adaptive` (Material You wallpaper sync), `Gradient`, and 7-stop `Rainbow` modes with `Directional`, `Circle`, and `Radial Sweep` shapes, start-side quick chips, `0°–360°` angle slider, `Color Strength`, and `Reverse Color Flow`.
- **Installed Font APK Discovery**: `FontManager` now scans installed Lockscreen / FlipFont / zFont APK packages on device and renders them in both the live studio preview and home/lockscreen widgets.
- **Corner Hamburger Studio Menu**: Consolidated Pro Mode toggle, Material 3 / iOS Liquid Glass UI switcher, Presets, Save Look, Reset, and **Advanced Font Visibility** toggles (`Hide System Fonts`, `Hide Extracted Fonts`, `Hide Font Packages`) into a clean top-right menu sheet.
- **Pro Mode ("Adjust the Unadjustable")**: Added deep optical & geometry controls including rim stroke thickness, inward bevel depth, 4-point corner starburst flares, glass core contrast, hollow solid outline width, mica veil & grain scale, frost tint strength, custom shadow X/Y & color, clock tilt, seconds ratio, widget padding, date format styles, and analog hand/tick controls.
- **Widget Tap Action**: Choose between opening **OneClock**, launching **Samsung Clock / Alarms**, or **Nothing**.

### Changed
- **Digits-Only Rendering**: Completely removed Card and Both background targets for a distraction-free lockscreen and home screen appearance.
- **Upgraded Optical Shaders**: Rebuilt **Liquid Glass** (watery core + vertical meniscus catchlight + inner droplet edge + chromatic caustic rim) and **Crystal Bevel** (smoked obsidian + mirrored diagonal facet cut + chamfer bevel + 4-point diamond starburst glints).
- **Layout & Performance**: Cached glyph shader geometry, strictly locked clock digits & dials to LTR under force-RTL, added uncapped custom `sp` font size input, and replaced Editorial/Orbital layouts with the font-free **Hands** analog dial.

## [v1.0] - Initial Release
- Initial One UI clock studio preview, custom `.ttf`/`.otf` font import, glyph width scaling, Solid/Glass/Mica finishes, and Android home/lockscreen widget provider.
