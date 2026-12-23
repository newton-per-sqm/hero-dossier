# Hero Dossier

An unofficial, offline-first Android character manager for the **How to be a Hero** tabletop role-playing system.

[App concept](APP_CONCEPT.md) · [Download APK](https://github.com/newton-per-sqm/hero-dossier/releases/latest)

## Screenshots

<p align="center">
  <a href="docs/screenshots/character-sheet.png"><img src="docs/screenshots/character-sheet.png" width="32%" alt="Mara Falk’s character sheet with hit points, aptitudes and skills"></a>
  <a href="docs/screenshots/inventory.png"><img src="docs/screenshots/inventory.png" width="32%" alt="Inventory with weapon attacks, damage dice and equipment"></a>
  <a href="docs/screenshots/dice-tray.png"><img src="docs/screenshots/dice-tray.png" width="32%" alt="Seven D10s on the tray for a critical hit with the revolver"></a>
</p>

Try the example character **Mara Falk**. Open **Inventory**, tap **Damage** under the revolver and roll the dice. Tap **Keep roll**, then **Characters** to return to the same spot in the inventory. Use the back arrow to return to the character list.

The info icon opens the quick rules. Look next to **Settings** on the character list or next to **Export** on the sheet.

## Features

- Seven-step character creator with contextual rules, point-allocation guidance and skill suggestions.
- Searchable, bilingual occupation and role catalogue with contextual skill suggestions and custom roles.
- Character portraits, appearance, background and personality.
- Custom skills, advantages, disadvantages and agreed compensation linking them.
- Interactive character sheet with health, inspiration points and dice checks.
- Custom weapons with linked attack skills, damage dice and modifiers.
- Quick rules, campaign management and session notes.
- Optional direct WebRTC sessions with [master-mind](https://github.com/newton-per-sqm/master-mind) and live dice sharing with the game master.
- Completed original HTBAH A4 character sheets in German or English, with additional pages for longer entries, and portable JSON character packages.
- German and English interface, examples, dice results, rule summaries and PDF labels.

The app works offline and stores data on your device. Settings allow you to select the system language, German or English. Existing character names and custom descriptions retain the language in which you entered them.

## Install

Download the APK from [Releases](https://github.com/newton-per-sqm/hero-dossier/releases) and open it on Android 8 (API 26) or newer. Android may ask you to allow installation from the application you downloaded it with.

## Roll on the dice tray

Hero Dossier opens a dice tray for digital rolls, including skill checks, rerolls, initiative, attacks, parries and damage. Hold the phone comfortably for a moment, then shake gently to throw. Tilt the phone to move dice across the felt. A swipe sets the direction of a throw. Tapping the tray or **Throw** also works without a sensor. The **Motion** switch remembers your preference on this device.

For a free roll, tap **Reroll** to throw the same dice again with the same modifier. **Reroll** records the current result before the next throw. **Keep roll** records the last result and closes the tray. A connected game master sees each recorded throw.

The speaker button remembers your sound preference on this device. Soft taps follow the dice as they roll over the felt, bounce off the rails and hit each other.

The gold D10 gives the tens on percentile rolls. The ivory D10 gives the units. A double zero counts as 100. Each throw samples the dice once. Movement controls the animation and collisions independently of the result. The app reads acceleration only with the tray active in the foreground. Sensor readings stay on the device.

Review the individual dice before choosing **Keep roll** or **Send result**. An attack that hits needs a second throw. Choose **Roll damage**, then throw the weapon's D10s. The app applies bonuses, critical hits and blood rage after the roll. A miss or a parry needs no damage dice.

## Join a master-mind table

Hero Dossier shows **Game mode 3 · Connected play** when you join a Master Mind 0.3.2 table. Each initiative, attack and parry request starts with **Digital** selected. Choose **Physical dice** to enter a roll for that request. The GM can include paper players in the same combat. Free play and guided play run locally on the GM's computer and require no phone. Solo play stays offline.

1. Open a character and go to **Campaigns → Join master-mind**. The most recently opened character is preselected. Choose a different one if needed. Its name becomes your display name. Choose **No character** for a guest name.
2. Scan the GM's QR code, paste the complete link, or choose **Find on Wi-Fi** and match the six-character table code. Search requires the GM to enable **List on Wi-Fi** on a trusted LAN. If multicast is unavailable, the QR code and link still work. Remote games require HTTPS.
3. Check the destination, tap **Join table** and wait for approval. Joining reveals your network address to the other endpoint and may use a discovery service configured by the host. The game master sees new rolls, including skill or weapon names, individual dice, modifiers, target, total, outcome and reroll information. With a selected character, rolls for other characters stay local. Free rolls still go to the table.
4. Optionally turn on **Share live sheet** after admission. The GM can see name, profession, HP, conditions, aptitudes, inspiration, skills, advantages, disadvantages, traits and weapons. The view omits notes, secrets, portraits, descriptions, internal IDs and past rolls. Turn sharing off to remove the view or select **Leave table** to disconnect. Sharing starts off for every new session. Switching screens does not switch the character shared with the GM.

When the GM selects you for combat, **Initiative requested** appears in the app. Review the selected hero's Action value and situational modifier. Choose **Roll initiative**, enter a physical D10 and choose **Send result**, or decline so the GM can handle the seat. A guest without a linked hero enters Action manually. Only the die, Action, modifier, total, source and request identifiers go directly to the GM. This works independently of live sheet sharing. The GM can record damage in the encounter.

Older master-mind tables can still receive ordinary rolls. Use the character sheet's Initiative button when the GM asks for a manual roll.

### Interactive combat

On your turn, choose an opponent from the names the GM has shared. Pick a weapon from the inventory of the character you joined with or fight unarmed. The app uses the weapon's linked skill or aptitude. Set any situational modifier, then roll digitally or enter a physical D100 and the individual damage dice on a hit. For an incoming attack, the GM can ask you to parry. Choose Action or a relevant skill, or pass.

On a hit, the app keeps your D100, weapon and target while you roll damage. Physical dice also require the individual damage rolls. When you tap **Send result**, the GM receives one response with your selection, adjusted check value, applicable damage formula and rage flag, and dice over the direct connection. Live sheet sharing remains optional. The GM reviews your attack and sends the confirmed result back to you.

If you take damage, check the proposed HP change. **Apply damage** updates the linked character only when the starting HP match your sheet. The confirmed amount already includes trait effects. **Record manually** leaves your HP unchanged. If the GM reverses the action, check your sheet and correct it if needed.

### Connection and permissions

Camera access is requested only when scanning. The [embedded ZXing scanner](https://github.com/journeyapps/zxing-android-embedded) works locally. The app uses a [connected-device foreground service](https://developer.android.com/develop/background-work/services/fgs/service-types#connected-device) during an active connection attempt or session. Allow the optional notification for a shortcut to leave. A partial wake lock keeps the CPU available for up to four hours and releases on disconnect. This can increase battery use. [Android Doze](https://developer.android.com/training/monitoring-device-state/doze-standby) and device-specific restrictions can still interrupt network access.

The lobby exchanges WebRTC connection details only. During temporary connection loss the app waits up to 30 seconds for the direct path to recover. A failed or closed channel requires a fresh join. There is no gameplay relay. See the [master-mind test guide](https://github.com/newton-per-sqm/master-mind/blob/main/TESTING.md) for cross-client tests and limitations.

## Development

### Build

Requires JDK 17, Android SDK Platform 36 and Build Tools 35.0.0. Open the project in Android Studio or configure `JAVA_HOME` and `ANDROID_HOME`, then run:

```sh
./gradlew :app:testDebugUnitTest :app:testReleaseUnitTest :app:assembleDebug :app:assembleRelease :app:lintRelease
```

The APK is built at `app/build/outputs/apk/debug/app-debug.apk`. Run instrumentation tests on a connected device or emulator with `./gradlew :app:connectedDebugAndroidTest`.

## Automated releases

GitHub Actions runs unit tests and compiles the app and instrumentation tests on pushes and pull requests. A tag matching the version in `app/build.gradle.kts`, such as `v0.5.0`, builds, verifies and publishes a non-debuggable production APK with its SHA-256 checksum. Build, signing and publication run in separate jobs. Third-party actions and the Gradle distribution are pinned.

The isolated signing job uses the original project's private key from the encrypted repository secret `ANDROID_DEBUG_KEYSTORE_BASE64`, preserving update compatibility with earlier Heldenakte installations. It verifies the published signing certificate and rejects debuggable APKs. Local production builds can use the same ignored `.local-signing/debug.keystore`. Keep the key private and back it up securely.

Character imports are checked on a worker thread for file size, JSON depth, collection sizes and field lengths. Embedded portraits are validated and decoded at bounded dimensions. Automatic cloud and device-transfer backups are explicitly disabled; character packages remain available for intentional export and import.

## Rules and attribution

Hero Dossier uses the HTBAH rules and a versioned character data format. The app rounds the critical success and failure intervals down to whole die faces; 1 and 100 are always critical. Custom or situational effects can be recorded and reflected in manual modifiers.

Based on the How to be a Hero e. V. and wiki community's [rulebook](https://howtobeahero.de), PDF edition dated 21 December 2026. The underlying wiki texts are licensed under [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/). The in-app summaries are adaptations. This is an independent, unofficial project.

The PDF export uses the original [German character sheet](https://howtobeahero.de/index.php/Datei:How_to_be_a_Hero_Charakterbogen.pdf) (Blackcat2447) and [English character sheet](https://howtobeahero.de/index.php/Datei:How_to_be_a_Hero_Charakterbogen_en.pdf) (Murmelgrumpf), provided by How to be a Hero e. V. and the wiki community under CC BY-NC-SA 4.0. The templates are rendered as 300 dpi backgrounds without interactive fields and completed with the app's calculated values and supplementary pages.

## License

Copyright © 2026 Hero Dossier contributors. The original source code and project documentation are licensed under [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International](LICENSE) (SPDX: CC-BY-NC-SA-4.0), matching the HTBAH rulebook's license. Sharing and adaptations are permitted under its attribution, non-commercial and share-alike terms. The [official license](https://creativecommons.org/licenses/by-nc-sa/4.0/) governs reuse. Third-party code, tools and dependencies, as well as user-imported content, retain their respective licenses and rights.
