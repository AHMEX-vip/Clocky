# Contributing to OneClock Studio

Thanks for helping make **OneClock** even sharper for Samsung One UI & Android lockscreens!

## Local Development Setup

1. Clone the repository and open it in Android Studio (JDK 21 / Android Gradle Plugin / API 36).
2. Run the unit & Robolectric test suite before making changes:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
3. Build a test APK to verify compilation:
   ```bash
   ./gradlew assembleDebug
   ```

## Coding Guidelines

- **Parity First**: Any optical, color-flow, or typography change in `ClockSimulatorStage.kt` should also be reflected 1:1 in `ClockBitmapRenderer.kt` so home and lockscreen widgets match the live preview.
- **RTL Protection**: Keep clock numeral and dial containers wrapped in `LayoutDirection.Ltr` so force-RTL settings never mirror time layouts.
- **Accessibility & Touch Targets**: Keep interactive controls `>= 48.dp`, assign `snake_case` `Modifier.testTag(...)` identifiers, and store user-facing text in `app/src/main/res/values/strings.xml`.
- **Clean Pull Requests**: Include a brief description, updated Robolectric unit tests in `ExampleRobolectricTest.kt` when adding config fields or renderers, and screenshots if changing UI layouts.
