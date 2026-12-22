# Hero Dossier (Heldenakte) – Android

[English](README.md)

Eine eigenständige, offline nutzbare Charakter-App für How to be a Hero. Der aktuelle Android-Entwurf enthält den siebenstufigen Editor, Charakterbilder, freie Fähigkeiten, verknüpfbare Vor- und Nachteile, Ausrüstung mit Waffen, einen spielbaren Bogen, digitale Würfel, Kurzregeln, Kampagnen und Datenaustausch.

## Installieren

Die aktuelle APK steht unter [GitHub Releases](https://github.com/newton-per-sqm/hero-dossier/releases) zur Verfügung. Auf einem Android-Gerät ab Android 8 (API 26) kann sie direkt geöffnet und installiert werden. Eine Veröffentlichung im Play Store ist für diese Entwicklungsfassung nicht erfolgt.

## Version 0.2.0

Die App unterstützt Deutsch und Englisch einschließlich Kurzregeln, Beispiele, Würfeloberfläche und PDF-Beschriftung. Die Sprache lässt sich unter Einstellungen wählen. GitHub Actions prüft Builds und erstellt signierte APKs bei Versionstags.

## Version 0.1.1

Die Formulare berücksichtigen die Größe der Bildschirmtastatur. Beim Fokussieren eines Eingabefeldes und während einer Änderung der Tastaturhöhe scrollt das Formular zum Feld. Eingabedialoge können vertikal gescrollt werden. Der Debug-Schlüssel ist derselbe wie in Version 0.1.0, sodass die App als reguläres Update installiert werden kann.

Die APK wurde aufgrund von Zeitüberschreitungen bei der Gradle-/Emulator-Freigabe mit dem bereits vorhandenen Kotlin-Compiler, der AGP-D8-Version und den Android-Signierwerkzeugen offline erstellt. Sieben Regeltests bestanden; der neue Tastatur-Regressionstest wurde kompiliert. Ein erneuter Emulator-Lauf war in dieser Sitzung nicht möglich.

## Entwickler-Build

- JDK 17, Android SDK Platform 36 und Build Tools 35.0.0 installieren.
- Das Verzeichnis in Android Studio öffnen oder `ANDROID_HOME` auf das SDK und `JAVA_HOME` auf JDK 17 setzen.
- `./gradlew :app:assembleDebug :app:testDebugUnitTest` ausführen.
- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Emulator: `./gradlew :app:connectedDebugAndroidTest` mit gestartetem Android-Gerät.

Der Gradle-Wrapper verwendet Gradle 8.13. Lokal kann ein ignorierter Debug-Schlüssel in `.local-signing/debug.keystore` bestehen bleiben, damit weitere Debug-Updates dieselbe Signatur verwenden. Die App besitzt keine Internetberechtigung. Der Link zum Wiki öffnet den externen Browser.

## Daten und Regeln

Die App speichert Version-1-JSON-Daten atomar im privaten Android-App-Speicher. Porträts werden als komprimierte Bilder abgelegt. Das portable Paket (`*.heldenakte.json`) enthält Charakterdaten, Porträt und Würfelverlauf und verwendet denselben versionierten Regelstand. PDF wird über Androids Dateiauswahl als mehrseitiger A4-Bogen gespeichert.

Die Berechnungen sind in `Rules.kt` von der Oberfläche getrennt. Kritische W100-Grenzen werden für ganzzahlige Würfelflächen nach unten gerundet; 1 und 100 bleiben immer kritisch. Damit umfasst der letzte 3%-Bereich bei Zielwert 70 die Ergebnisse 98–100. Das Regelwerk enthält an dieser Stelle ein widersprüchliches Beispiel mit 97–100. Die App verwendet die ganzzahlige Intervallregel. Nachteilproben folgen der expliziten Untergrenze (Wurf unter dem Betrag des negativen Wertes).

Situative Regeleffekte und individuelle Vereinbarungen werden notiert und über manuelle Modifikatoren berücksichtigt. Klar definierte Werte für Besserwisser, Chronische Dummheit, Lederhaut, Leichter Schlaf, Blutrausch und Glücklicher Tollpatsch sind im Regelkern bzw. Spielbogen berücksichtigt. Bei Inselbegabung werden die betreffenden Modifikatoren im Würfeldialog vom Spieler entsprechend der Absprache gesetzt.

## Quelle

How to be a Hero e. V. und Wiki-Community, Regelwerk (PDF-Fassung, Stand 21. Dezember 2026), [howtobeahero.de](https://howtobeahero.de). Die überwiegend selbst formulierten Kurzregeln orientieren sich an dieser Fassung. Die zugrunde liegenden Wiki-Texte stehen gemäß dem PDF unter [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/). Die App ist ein eigenständiges, inoffizielles Projekt. Das Beispielporträt Mara Falk wurde für den Entwurf generiert.
