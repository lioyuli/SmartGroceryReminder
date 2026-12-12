# Contributing to CartWayfinder

Thank you for your interest in contributing to CartWayfinder!

## Getting Set Up

1. Fork the repository and clone your fork locally.
2. Open the project in Android Studio (JDK 17, Android SDK 35).
3. Verify the project builds cleanly:

   ```bash
   # Linux / macOS
   ./gradlew assembleDebug

   # Windows
   .\gradlew.bat assembleDebug
   ```

## Making Changes

1. Create a new branch from `master` for your feature or fix:

   ```bash
   git checkout -b feat/your-feature-name
   ```

2. Follow the existing Kotlin and Jetpack Compose conventions in the codebase:
   - Keep Room schema changes backwards-compatible with explicit `Migration` implementations in `AppDatabase.kt`.
   - Keep shop discovery implementations behind `ShopDiscoverySource` so providers remain swappable.
   - Respect the offline-first, no-tracking design (avoid adding analytics or third-party trackers).
3. Test your changes on an emulator or physical device, especially if touching location permissions, geofencing, or Room migrations.
4. Keep commits focused and descriptive.

## Opening a Pull Request

- Describe what changed and why.
- Mention any device/emulator testing you performed (and Android API level if relevant).
- Include screenshots for UI changes when helpful.
- Ensure no local configuration files (such as `local.properties` or keystores) are committed.
