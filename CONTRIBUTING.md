# Contributing to HackerTube

Thank you for helping make **HackerTube** better!

## Getting Started

1. **Fork & clone** the repository:
   ```bash
   git clone https://github.com/Kalpeshw777/HackerTube.git
   cd HackerTube
   ```
2. **Open in Android Studio** (Android Gradle Plugin 9.0+, JDK 17, Android SDK 36) or build from the command line:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. **Install on a connected device/emulator**:
   ```bash
   ./gradlew installDebug
   ```

## Pull Request Checklist

- Keep `minSdk = 26` compatibility intact and guard API 31+ / API 33+ calls properly.
- Run `./gradlew testDebugUnitTest` and verify `assembleDebug` passes before opening a PR.
- Add unit tests in `app/src/test/kotlin/org/hackertube/app/` for data or formatter changes.
- Keep commits focused and descriptive.

## Reporting Bugs or Suggesting Features

Use the issue templates in `.github/ISSUE_TEMPLATE/` so we have your device model, Android version, and repro steps.
