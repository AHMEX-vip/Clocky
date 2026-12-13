<div align="center">

<img src="docs/images/logo.png" alt="OneClock Logo" width="72" height="72" />

# OneClock Studio

**Custom Optical Lockscreen & Home Clock Studio for Android & One UI**

[![Version](https://img.shields.io/badge/Version-v2.0-3B82F6?style=for-the-badge)](CHANGELOG.md)
[![Platform](https://img.shields.io/badge/Android-API%2024%2B-34C759?style=for-the-badge&logo=android&logoColor=white)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](app/build.gradle.kts)
[![CI Build](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)](.github/workflows/build-apk.yml)

<br />

<img src="docs/images/hero-banner.jpg" alt="OneClock Liquid Glass Showcase" width="100%" />

</div>

---

## Overview

**OneClock** is a native Kotlin & Jetpack Compose clock customization studio built for **Samsung One UI (including LockStar / Good Lock on One UI 6.1+)** and modern Android devices. Design ultra-crisp, **digits-only** home screen and lockscreen clock widgets with custom `.ttf`/`.otf` fonts, installed **Lockscreen / FlipFont APK packages**, true variable width axes, multi-stop color flow gradients, and layered optical materials inspired by **iOS 26 Liquid Glass** and **Faceted Crystal Bevel**.

---

## Visual Showcase

<p align="center">
  <img src="docs/images/materials-showcase.jpg" alt="OneClock Optical Materials and Layouts" width="100%" />
</p>

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/images/lockscreen-lockstar.jpg" alt="OneClock on Samsung LockStar" width="100%" />
      <br /><sub><b>Samsung One UI 6.1 LockStar</b><br/>Edge-to-edge custom glass widget</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/images/studio-liquid-glass.jpg" alt="Liquid Glass Studio" width="100%" />
      <br /><sub><b>iOS Liquid Glass Engine</b><br/>Watery refraction &amp; caustic rim</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/images/studio-crystal-bevel.jpg" alt="Crystal Bevel Studio" width="100%" />
      <br /><sub><b>Faceted Crystal Bevel</b><br/>Obsidian facets &amp; specular edge</sub>
    </td>
  </tr>
</table>

---

## Key Features

### 1. Five Optical Clock Materials (Digits-Only)
All widgets and previews render cleanly in **Digits-only mode** with zero bulky card backgrounds:
- **Liquid Glass**: Translucent watery glass core tinted by the Color Engine, curved vertical meniscus catchlights, glossy droplet inner edge, chromatic caustic fringe, and crisp specular rim.
- **Crystal Bevel**: Smoked obsidian base with mirrored diagonal diamond facet cuts, sculpted chamfer bevels, razor edge contours, and 4-point diamond starburst glints.
- **Frosted Blur**: Diffused Gaussian frost pigment texture with adjustable blur density and frost tint strength.
- **Mica**: Satin ambient surface tint with crystalline grain scale and dark veil depth.
- **Solid**: Crisp opaque pigment or hollow outline contour mode with directional shadow depth.

### 2. Clock Color & Flow Studio
- **Color Modes**: **Single**, **Adaptive** (live Material You wallpaper accent sync), **Gradient** (two-tone custom blend), and **Rainbow** (7-stop full spectrum).
- **Flow Shapes**: **Directional** (linear), **Circle** (radial from center), and **Radial Sweep**.
- **Precision Controls**: Quick start-side direction chips (`Up ↓`, `Down ↑`, `Left →`, `Right ←`, `Corner ↘`), custom **0°–360°** gradient angle slider, **Color Strength (`10%–100%`)**, and **Reverse Color Flow** toggle.

### 3. Advanced Font Engine & Font APK Discovery
- **Bundled Studio Fonts**: Variable **Roboto Flex** (`wdth` + `wght`), **Outfit**, **Space Grotesk**, **Oswald**, **JetBrains Mono**, **Playfair Display**, and **Plus Jakarta Sans**.
- **Installed Font APK Scanner**: Automatically discovers user-installed **Lockscreen / FlipFont / zFont APK packages** on your device and safely extracts `.ttf`/`.otf`/`.ttc` typefaces for both preview and home/lockscreen widgets.
- **Custom Import & Uncapped Size**: Import `.ttf` / `.otf` files directly, stretch glyph width (`50%–180%`), and enter any custom font size in `sp` with no upper cap.
- **Hamburger Menu Font Visibility Filters**: Toggle **Hide System Fonts**, **Hide Extracted Fonts**, or **Hide Font Packages (APKs)** on demand from the corner Studio Menu.

### 4. Layouts, RTL Support & Widget Actions
- **3 Clock Layouts**: **Stacked** (One UI Lockscreen with optional inline-aligned `:SS` seconds), **Inline** (`HH:MM:SS` horizontal), and **Hands** (font-free analog dial with customizable ticks & hand weights).
- **Dual App UI Themes**: Switch seamlessly between **Material 3** and **iOS Liquid Glass** studio chrome from the corner Studio Menu.
- **Simple & Pro Modes**: Clean starter experience with 1-tap **Pro Mode** unlocking deep optics (rim stroke width, inward bevel depth, corner flares, glass core contrast, solid hollow outline, mica veil/grain, shadow X/Y/color, tilt, seconds ratio, edge padding, and date formats).
- **Configurable Widget Tap**: Open **OneClock Studio**, launch **Samsung Clock / Alarms**, or set to **Nothing** (tap disabled).

---

## Project Structure

```text
OneClock/
├── .github/
│   ├── ISSUE_TEMPLATE/         # Structured bug report & feature request forms
│   └── workflows/build-apk.yml # CI unit tests + debug APK build & GitHub Release
├── app/
│   ├── src/main/
│   │   ├── java/com/example/
│   │   │   ├── data/           # FontManager (APK/TTF/System scanner) & DataStore repo
│   │   │   ├── model/          # ClockConfig, ColorMode, FlowShape, Texture & Preset models
│   │   │   ├── ui/             # OneClockScreen, ViewModel, ClockColorEngine & components
│   │   │   └── widget/         # OneClockWidgetProvider & ClockBitmapRenderer
│   │   └── res/                # Bundled variable/display fonts, adaptive icons, strings
│   └── src/test/               # Robolectric unit tests for preferences, fonts & rendering
├── docs/images/                # README showcase banners & device screenshots
├── CHANGELOG.md                # Release history
└── CONTRIBUTING.md             # Contributor & build guide
```

---

## Build & Test Locally

**Requirements:** JDK 21, Android SDK (API 36), Gradle 9+ (wrapper included).

```bash
# Run Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Generated APK output:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Contributing

Contributions, font engine improvements, and optical shader ideas are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md) and [CHANGELOG.md](CHANGELOG.md) for details.
