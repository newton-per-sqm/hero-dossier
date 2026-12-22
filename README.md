# Hero Dossier

An unofficial, offline Android character manager for the **How to be a Hero** tabletop role-playing system.

[App concept](APP_CONCEPT.md) · [Download APK](https://github.com/newton-per-sqm/hero-dossier/releases/latest)

## Features

- Seven-step character creator with contextual rules, point-allocation guidance and skill suggestions.
- Character portraits, appearance, background and personality.
- Custom skills, advantages, disadvantages and agreed compensation linking them.
- Interactive character sheet with health, inspiration points and dice checks.
- Custom weapons with linked attack skills, damage dice and modifiers.
- Quick rules, campaign management and session notes.
- PDF character sheets and portable JSON character packages.
- German and English interface, examples, dice results, rule summaries and PDF labels.

The app works offline and stores data on your device. Settings allow you to select the system language, German or English. Existing character names and custom descriptions retain the language in which you entered them.

## Install

Download the APK from [Releases](https://github.com/newton-per-sqm/hero-dossier/releases) and open it on Android 8 (API 26) or newer. Android may ask you to allow installation from the application you downloaded it with.

## Development

Requires JDK 17, Android SDK Platform 36 and Build Tools 35.0.0. Open the project in Android Studio or configure `JAVA_HOME` and `ANDROID_HOME`, then run:

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The APK is built at `app/build/outputs/apk/debug/app-debug.apk`. Run instrumentation tests on a connected device or emulator with `./gradlew :app:connectedDebugAndroidTest`.

## Automated releases

GitHub Actions runs unit tests and compiles the app and instrumentation tests on pushes and pull requests. A tag matching the version in `app/build.gradle.kts`, such as `v0.2.0`, also builds, verifies and publishes a signed APK with its SHA-256 checksum.

The release job uses the original project's signing key from the encrypted repository secret `ANDROID_DEBUG_KEYSTORE_BASE64`, so APKs can update existing Heldenakte installations. The key must use the Android debug alias and passwords configured in Gradle. Keep signing keys private and back them up securely. The repository excludes local keys and build outputs.

## Rules and attribution

Hero Dossier uses the HTBAH rules and a versioned character data format. The app rounds the critical success and failure intervals down to whole die faces; 1 and 100 are always critical. Custom or situational effects can be recorded and reflected in manual modifiers.

Based on the How to be a Hero e. V. and wiki community's [rulebook](https://howtobeahero.de), PDF edition dated 21 December 2026. The underlying wiki texts are licensed under [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/). The in-app summaries are adaptations. This is an independent, unofficial project.

## License

Copyright © 2026 Hero Dossier contributors. The original source code and project documentation are licensed under [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International](LICENSE) (SPDX: CC-BY-NC-SA-4.0), matching the HTBAH rulebook's license. Sharing and adaptations are permitted under its attribution, non-commercial and share-alike terms. The [official license](https://creativecommons.org/licenses/by-nc-sa/4.0/) governs reuse. Third-party code, tools and dependencies, as well as user-imported content, retain their respective licenses and rights.
