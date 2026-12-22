# HTBAH-Charakter-App

Entwurf für die gemeinsame Planung, Stand 22. Dezember 2026. Umfang mit dem Nutzer abgestimmt, Detailfragen offen.

## Produktidee

Eine native Android-App, mit der Spieler ihre Charaktere für How to be a Hero entwerfen, die Regeln bei der Punkteverteilung anwenden und ihre Figuren am Spieltisch verwalten können. Die App soll auch ohne Vorkenntnisse benutzbar sein und eigene Fähigkeiten, Settings und Charakterideen unterstützen.

D&D Beyond dient mit geführter Erstellung, visuellen Auswahlkarten, Detailansichten mit Hilfen, Namens- und Porträtauswahl sowie einem digitalen Charakterbogen als Referenz für die Bedienung. Die Gestaltung erhält eine eigene, settingübergreifende visuelle Sprache.

## Abgestimmter Funktionsumfang für Version 1

- Geführte Charaktererstellung einschließlich der rechnerischen Regeln und des optionalen Moduls für Vor- und Nachteile.
- Charaktergestaltung mit lokal importiertem Porträt, Aussehen, Identität, Persönlichkeit und Hintergrundgeschichte.
- Spielbarer digitaler Charakterbogen mit Lebenspunkten, Geistesblitzpunkten, antippbaren Würfelproben und Inventar.
- Integrierter digitaler Würfel für Fähigkeits-, Begabungs- und freie Würfe, Initiative und Schadenswürfe.
- Kompakte, offline verfügbare Kurzregeln mit kontextbezogenen Erklärungen und Verweisen auf das vollständige Regelwerk.
- Druckbarer A4-PDF-Export des Charakterbogens.
- Vollständige lokale Speicherung einschließlich importierter Bilder und portables Import-/Exportformat für Charaktere. Die Kernfunktionen stehen offline zur Verfügung.

Die Kampagnenverwaltung ist eine noch offene Option für Version 1. Vorgeschlagen wird eine kleine lokale Verwaltung von Kampagnen mit Name, Setting, Beschreibung, zugeordneten Charakteren und Sitzungsnotizen. Mehrspieler-Synchronisation, Spielleiterkonten und Freigaben können später bei Bedarf geplant werden.

## Aufbau der App

| Ansicht | Aufgaben |
| --- | --- |
| Meine Charaktere | Charaktere mit Porträt, Name, Beruf und Setting anzeigen, Entwürfe fortsetzen, Charaktere anlegen und duplizieren |
| Charakter erstellen | Schrittweise Erstellung mit Zwischenspeicherung und freiwilligen Vorlagen |
| Charakterbogen | Persönlichkeit, Begabungen, Fähigkeiten, Lebenspunkte, Geistesblitzpunkte und Inventar anzeigen |
| Charakter bearbeiten | Punkte, Hintergrund, Porträt, Ausrüstung und vereinbarte Sonderregeln ändern |
| Regelwerk | Durchsuchbare Kurzregeln, kontextbezogene Erklärungen und Verweise auf das vollständige Regelwerk |
| Würfel | Freie Würfe ausführen, letzten Würfelverlauf und Wiederholungswürfe einsehen |
| Kampagnen (optional) | Lokale Kampagnen anlegen und Charaktere zuordnen, Notizen zu Spielabenden verwalten |

### Geführte Erstellung

1. **Konzept** – Setting, Beruf/Rolle und erste Charakteridee. Freie Eingabe oder optionale Archetypen als Inspirationshilfe.
2. **Identität und Aussehen** – Name, Alter, Geschlecht, Statur, Religion, Familienstand, Porträt und Beschreibung des Aussehens. Namens- und Hintergrundideen können optional angeboten werden.
3. **Charaktergeschichte** – Herkunft, Motivation, Ziele, Beziehungen, Persönlichkeit und Geheimnisse als optionale Freitextfelder.
4. **Fähigkeiten** – Fähigkeiten suchen, aus Vorschlägen auswählen oder selbst erstellen und einer Begabung zuordnen. In Handeln, Wissen und Soziales aus dem gemeinsamen Startbudget verteilen. Begabungsboni und Geistesblitzpunkte live berechnen. Änderungen an einer Fähigkeit können die Werte aller Fähigkeiten ihrer Begabung beeinflussen.
5. **Vor- und Nachteile** – Optionales Regelmodul. Frei definierbare Nachteile mit Begabungsgruppe, negativem Wert und situativem Auslöser bzw. rein erzählerischem Effekt. Freie Vorteile mit Beschreibung entweder eigenständig vereinbaren oder einem konkreten Nachteil als Ausgleich zuordnen. Zusätzliche Fähigkeitspunkte und Lebenspunkte fließen nach der Vereinbarung automatisch in Budget und Maximum ein; Ausrüstung, Geld und Sonderregeln im Freitext erfassen. Eigene Charakteristika können ebenfalls angelegt werden (maximal zwei aktive). Bei geändertem Punktebudget die Folgen live sichtbar machen.
6. **Ausrüstung** – Inventar, Geld, Waffen und Gegenstände frei erfassen. Waffenschaden im passenden Würfelformat erfassen. Richtwerte sind an das Setting anpassbar.
7. **Überprüfen und abschließen** – Steckbrief und Werte gemeinsam prüfen, offene Punkte und Regelverletzungen anzeigen und gespeicherten Charakterbogen öffnen. Der Charakter kann unmittelbar gespielt, exportiert oder optional einer Kampagne zugeordnet werden.

Jeder Schritt enthält eine aufklappbare, kontextbezogene Hilfe mit kurzen Beispielen. In der Fähigkeitenverteilung erklären Hilfen Begabungsbonus, Runden, Geistesblitzpunkte und Grenzen und nennen zur gewählten Rolle und Begabungsgruppe passende Fähigkeitsvorschläge. Vorschläge lassen sich mit einem veränderbaren Startwert übernehmen, sofern das Budget ausreicht. Basispunkte lassen sich exakt eingeben oder schrittweise ändern. Jeder Schritt bleibt erreichbar, der aktuelle Fortschritt ist sichtbar. Entwürfe können jederzeit gespeichert und später fortgesetzt werden. Optionale Schritte sind überspringbar. Ein Entwurf darf unvollständig sein. Beim Abschließen müssen Pflichtangaben und die gewählten Regelbedingungen erfüllt sein.

### Beispiel für die Punkteverteilung

- 400 Startpunkte, davon 130 Handeln, 150 Wissen, 120 Soziales.
- Handeln ergibt 13 Begabung und 1 Geistesblitzpunkt.
- Wissen ergibt 15 Begabung und 2 Geistesblitzpunkte.
- Soziales ergibt 12 Begabung und 1 Geistesblitzpunkt.
- Eine Fähigkeit mit 60 eingesetzten Handeln-Punkten erreicht 73.
- Bei einer alternativen Verteilung der 130 Handeln-Punkte würde eine Fähigkeit mit 90 Punkten den Wert 103 erreichen. Die App zeigt den Konflikt und ermöglicht das Umverteilen der überschüssigen Punkte.

Die Android-Oberfläche zeigt während der Bearbeitung das Restbudget und pro Fähigkeit sowohl die investierten als auch die daraus errechneten Punkte.

## Regelmodell

| Regel | Umsetzung | PDF-Seite |
| --- | --- | --- |
| Startbudget | Standardmäßig 400 Fähigkeitspunkte. Abweichungen sind als mit der Spielleitung vereinbarte Änderungen zu erfassen. | 18, 21 |
| Begabungen | Handeln, Wissen, Soziales. Jede Fähigkeit gehört einer Gruppe an. | 9–14 |
| Begabungswert | Summe der investierten Fähigkeitspunkte in der Gruppe durch 10, kaufmännisch gerundet. | 9–10, 21 |
| Geistesblitzpunkte (GBP) | Begabungswert durch 10, kaufmännisch gerundet. Gruppenweise Maximal- und Restwerte. | 16, 21 |
| Fähigkeitswert | Investierte Punkte plus Begabungswert. Ein freiwilliger Verzicht auf den Bonus pro Fähigkeit ist möglich. | 14, 21–22 |
| Grenzen | Investierte Punkte größer als 0, endgültige Fähigkeiten höchstens 100. Regelkonflikte abbilden und auflösen lassen. | 21–22 |
| Nachteil | Negativer Wert in zugehöriger Gruppe ohne Einfluss auf Begabungsberechnung oder Fähigkeitsbonus. Ausgleich mit Spielleitung vereinbaren; frei definierte Vorteile können einem konkreten Nachteil zugeordnet werden. | 18 |
| Charakteristika | Optional, höchstens zwei, frei definierbar. Konkrete Regeleffekte oder situative Eigenschaften sind möglich. | 18–20 |
| Lebenspunkte (LP) | Standardmaximum 100. Aktuelle LP separat verwalten. Unter 10 LP oder Verlust von mehr als 60 LP bei einem Angriff löst Bewusstlosigkeit aus. Bei 0 LP stirbt der Charakter. | 15 |
| Probe | W100 gegen Fähigkeits- bzw. Begabungswert, mit situativem Bonus/Malus. Kritische Bereiche aus Probe und Gegenwahrscheinlichkeit. Die 1 und 100 sind immer kritisch. | 8, 25 |
| GBP einsetzen | Wiederholungswurf in derselben Begabung nach einem gewöhnlichen Fehlschlag. Verbrauch protokollieren. Wiederaufladen bei neuem Abenteuer bzw. Spielabend. | 16–17 |
| Initiative | W10 + Handeln, neuer Wurf pro Kampf. | 26–27 |
| Schaden | Waffen können W10-Würfel und einen festen Bonus verwenden. Kritischer Waffentreffer verdoppelt den ermittelten Schaden. | 28–29 |

Die Grenzen kritischer Würfe benötigen eine genaue Festlegung vor Implementierung: Das Beispiel auf S. 25 zählt 97 bis 100 zum letzten 3%-Bereich. Das sind vier Würfelergebnisse. Auch für nicht ganzzahlige 10%-Grenzen wird dort keine ausdrückliche Rundungsmethode angegeben. Diese Entscheidung gehört zur Regelumsetzung und soll dokumentiert werden.

Einige Beispiel-Charakteristika haben eindeutig quantifizierte Effekte, etwa ein Fähigkeitsmaximum von 50 und zusätzliche GBP bei Besserwisser. Solche Effekte können in den Berechnungen berücksichtigt werden. Situative Effekte wie ein konkreter Initiative-Malus für Lederhaut oder die Erholung von Bewusstlosigkeit hängen von der Spielleitung ab. Der Spielbogen soll solche Entscheidungen erfassen und dem Spieler die Wahl lassen. Auch individuelle Startbudgets und optionale Module müssen beim erneuten Öffnen eines Charakters erhalten bleiben.

## Digitaler Spielbogen

- Kopfbereich: Porträt, Name, Beruf, Setting und aktueller Zustand.
- Lebenspunkte: Schaden/Heilung erfassen und letzte Änderungen rückgängig machen.
- Begabungen: drei Gruppen mit Wert, verfügbaren Geistesblitzpunkten und direkt antippbaren Fähigkeiten.
- Proben: W100 gegen Fähigkeits- bzw. Begabungswert, optionaler Modifikator, Ergebnis und Wiederholungswurf via GBP, soweit zulässig.
- Ausrüstung: Gegenstände, Mengen und Notizen sowie eigene Waffen mit Namen, zugeordneter Angriffsfähigkeit oder Begabung, Anzahl W10 und festem Schadensbonus bzw. -malus. Angriffs- und Schadenswürfe direkt aus dem Inventar auslösen; nach einem erfolgreichen Angriff zur Schadensberechnung wechseln. Kritische Treffer verdoppeln den ermittelten Schaden.
- Charakter: Profil, Aussehen, Hintergrund, Charakteristika und Nachteile.
- Export: transportable Charakterdaten einschließlich Porträt und ein sauberer A4-Charakterbogen. Die Darstellung orientiert sich an den Feldern des HTBAH-Standardbogens auf S. 31. Zusätzliche Fähigkeiten und Notizen werden bei Bedarf auf Folgeseiten ausgegeben.

## Integrierte Kurzregeln

Ein eigenständiger, offline verfügbarer Bereich erklärt die wichtigsten Regeln in eigenen Worten und anhand kurzer Beispiele. Die Kapitel können über eine Suche und eine kompakte Themenübersicht aufgerufen werden.

| Thema | Inhalt |
| --- | --- |
| Schnellstart | Pen-and-Paper-Prinzip, Spielleitung und Spielende, benötigte Würfel |
| Charaktererstellung | 400 Startpunkte, Begabungen, Fähigkeitswerte und kaufmännisches Runden |
| Würfeln und Proben | W100-Prinzip, Fähigkeits- und Begabungsproben, Modifikatoren, kritische Ergebnisse |
| Geistesblitzpunkte | Ermittlung, Verwendung, Grenzen der Wiederholung und Regeneration |
| Lebenspunkte | Lebenspunkte, Schaden, Bewusstlosigkeit und Tod |
| Vor- und Nachteile | Optionales Modul, Nachteile, Charakteristika und Absprachen mit der Spielleitung |
| Kampf | Initiative, Überraschung, Angriff, Parade, Schaden und Waffenrichtwerte |

Die Kapitel sind mit dem jeweiligen Abschnitt und der Seitenzahl der PDF-Fassung verknüpft. In der Erstellung und im Spielbogen führen kleine Hilfesymbole direkt zum passenden Kurzregelkapitel. Eine Regelversionsangabe und ein Link zum HTBAH-Wiki erleichtern das Nachschlagen und die spätere Aktualisierung.

## Digitaler Würfel

- **Direkte Fähigkeitsprobe:** Antippen des Endwerts öffnet einen Würfeldialog mit Fähigkeit und Zielwert. Spieler können optional einen von der Spielleitung genannten Modifikator eingeben und auf W100 würfeln.
- **Direkte Begabungsprobe:** Antippen von Handeln, Wissen oder Soziales führt den W100-Wurf auf den Begabungswert aus, etwa bei einer ungelernten Aktion.
- **Ergebnis:** Gewürfelte Zahl, Zielwert und Modifikator sichtbar darstellen. Erfolg, Misserfolg, kritischer Erfolg und kritischer Misserfolg durch klare Texte, Farben und Symbole unterscheiden.
- **Geistesblitz:** Bei einem regulären Misserfolg und verfügbaren GBP der passenden Begabung wird eine Schaltfläche für den Wiederholungswurf angeboten. Der Verbrauch und beide Ergebnisse bleiben im Verlauf erkennbar.
- **Initiative:** W10 + aktueller Handeln-Wert, Würfelwert und Summe anzeigen.
- **Angriff, Parade und Schaden:** Angriff bzw. Parade auf die passende Fähigkeit oder Begabung würfeln. Waffen werden im Inventar angelegt und bearbeitet. Jedes Schadensprofil umfasst die Anzahl W10 und einen festen Modifikator sowie die zugehörige Angriffsfähigkeit oder Begabung. Die Angriffswürfe verwenden deren aktuellen Endwert. Bei einem kritischen Angriff kann der errechnete Schaden verdoppelt werden. Bei einem erfolgreichen Angriff bietet die App direkt einen Schadenswurf mit der gespeicherten Formel an und übernimmt einen kritischen Treffer automatisch. Ein unabhängiger Schadenswurf ist ebenfalls möglich; die Spielleitung entscheidet die tatsächliche Auswirkung.
- **Freier Würfel:** W6, W10, W20 und W100 individuell auswählen, mehrere Würfel und einen festen Modifikator kombinieren, Einzelergebnisse und Summe anzeigen. Der freie Wurf bleibt unabhängig von Charakterwerten.
- **Verlauf:** Zeitpunkt, Wurfart, Fähigkeit, Modifikator, Ergebnis und ggf. GBP-Verbrauch lokal speichern. Die Würfelanimation kann kurz gehalten oder übersprungen werden.

Beispiel: Klettern 43 Basispunkte + 12 Begabung ergibt einen Zielwert von 55. Eine Erschwernis um 10 senkt ihn auf 45. Ein Wurf von 31 ist erfolgreich. Bei einem gewöhnlichen Fehlschlag kann ein verfügbarer Handeln-Geistesblitzpunkt für einen Wiederholungswurf genutzt werden.

## Visuelle Gestaltung

Vorgeschlagen ist eine moderne, ruhige Oberfläche im Stil eines illustrierten Rollenspiel-Dossiers mit großen Porträts, klaren Zahlen, einer gut lesbaren Schrift und einem eigenen Farbsystem für Handeln, Wissen und Soziales. Das zentrale Design funktioniert für historische, moderne, fantastische und futuristische Settings. Dunkle und helle Farbschemata sind möglich.

| Charakterübersicht | Punkteverteilung | Spielbogen |
| --- | --- | --- |
| Porträt, Name, Beruf und Setting als Charakterkarte; prominent platzierte Aktion „Neuer Charakter“. | Feststehendes Restbudget; Karten für die drei Gruppen; Eingabewert, Bonus und Endwert pro Fähigkeit; „Fähigkeit hinzufügen“. | Porträt und kompakter Status oben; LP und GBP prominent; antippbare Fähigkeiten; Reiter für Spielwerte, Ausrüstung und Geschichte. |

Die untere Navigation bietet „Charaktere“, „Würfel“ und „Regeln“ sowie gegebenenfalls „Kampagnen“. Im Bearbeitungsmodus weicht sie der Schrittnavigation mit Zurück, Fortschritt und Weiter. Im Spielbogen wechseln Spieler zwischen Fähigkeiten, Ausrüstung und Profil.

Die Berechnungen bleiben beim Tippen nachvollziehbar. Hilfetexte und Regelverweise erscheinen bei Bedarf in einem Dialog oder einer Detailansicht. Ein Portrait und die wichtigsten Charakterwerte bleiben der rote Faden durch Erstellung und Spielbetrieb.

### Erster visueller Entwurf

Arbeitstitel **Heldenakte**. Die Entwurfsrichtung verbindet ein warmes, illustriertes Rollenspiel-Dossier mit der Bedienstruktur einer Android-App. Eine grüne Akzentfarbe markiert Hauptaktionen. Handeln wird durch einen warmen Kupferton, Wissen durch Blau und Soziales durch Violett gekennzeichnet. Die Farben werden immer von Text und Symbolen begleitet. Die Oberfläche nutzt klare serifenlose Bedienelemente, Serifenschrift für die großen Titel und abgerundete Karten. Das helle und das dunkle Farbschema sollen die gleiche Informationshierarchie erhalten.

Die ersten interaktiven Mockups zeigen dreizehn Ansichten: Charakterübersicht, Konzept, Identität und Aussehen, Hintergrund, Fähigkeiten, Vor- und Nachteile, Inventar, Abschluss, Spielbogen, Würfel, Kurzregeln, Kampagnen und Export. Ein Beispielcharakter demonstriert die Punkteberechnung, Lebenspunkte, Geistesblitzpunkte und eine Fähigkeitsprobe mit Modifikator. Die PDF- und Datenaustauschansicht sowie die Kampagnenaktionen dienen zunächst als Bedienvorschau. Der Arbeitstitel, die Farbpalette sowie die Gewichtung von Porträts und Spielwerten können in der nächsten Designrunde angepasst werden.

## Technischer Vorschlag

Android nativ mit Kotlin und Jetpack Compose, Material 3 als Grundlage für eine eigene Oberfläche. Eine von der UI unabhängige Kotlin-Regellogik berechnet alle abgeleiteten Werte. Die umgesetzte erste Version speichert Charaktere, Entwürfe, Fähigkeiten, Inventar und Spielzustand in einer atomar geschriebenen, versionierten JSON-Datei im privaten App-Speicher. Bilder werden über die Android-Dateiauswahl importiert und komprimiert lokal gespeichert. Ein portables JSON-Paket mit Schema- und Regelversionsangabe und eingebettetem Porträt dient dem verlustfreien Datenaustausch. Androids Dateiauswahl und Teilen-Funktion ermöglichen Export und Import. PDF dient als druckbares Format.

Das Datenmodell umfasst einen Charakter, die drei Begabungsgruppen, frei definierte Fähigkeiten (investierte Punkte, Begabung, Bonusoption), Charakteristika, Nachteile, vereinbarte Regeländerungen, Porträt, Inventar und aktuelle Spielwerte. Begabungen, Fähigkeitswerte und maximale GBP werden abgeleitet. Aktuell verfügbare GBP und LP werden gespeichert.

Das Regelmodell kann später um weitere Module erweitert werden. Die Tests sollen insbesondere kaufmännisches Runden, Punktebudget, indirekte Auswirkungen der Bonusberechnung, GBP-Verbrauch und kritische Würfelgrenzen abdecken.

## Entwicklungsplan

1. **Bedienkonzept und Prototyp:** Visueller Entwurf von Charakterübersicht, Erstellung, Design und Spielbogen mit Beispieldaten. Ablauf auf einem Android-Smartphone im Hochformat prüfen.
2. **Regelkern und Speicherung:** Datenmodell, atomare lokale Datenhaltung, Berechnungen, Grenzwerte, Regelversion, Tests und lokale Charakterentwürfe.
3. **Charaktereditor:** Konzept, Identität, Porträtimport, Hintergrund, freie Fähigkeiten, Vor- und Nachteile, Inventar und Abschlussprüfung.
4. **Spielbogen und Würfel:** LP, GBP, direkte W100-Proben, freie Würfe, Initiative und Schaden, Verlauf und Rückgängig-Funktion.
5. **Kurzregelwerk:** Offline-Regelübersicht mit Suche und Kontextlinks aus Editor und Spielbogen, Quellen und Regelversion dokumentieren.
6. **Datenaustausch:** Portables Charakterpaket mit Profilbild, PDF-Export, Wiederherstellung und Prüfung importierter Daten. Druckqualität und Darstellung langer Charakterdaten testen.
7. **Optionales Kampagnenmodul:** Kampagnenübersicht, Charakterzuordnungen und Sitzungsnotizen. Umfang gemeinsam entscheiden.
8. **Version 1:** Durchgängige Einrichtung und Nutzung eines oder mehrerer Charaktere offline auf einem echten Android-Gerät und im Emulator verifizieren.

## Abnahmekriterien für Version 1

- Einsteiger erstellen einen vollständigen Charakter über einen verständlichen Dialog, erfahrene Spieler können alle Schritte frei bearbeiten.
- Die Punkteverteilung zeigt Budget, gruppenweite Änderungen, Endwerte und Regelkonflikte korrekt an. Entwürfe können auch bei noch nicht ausgeglichenem Budget gespeichert werden.
- Profilbild, Hintergrund und Charakterdaten bleiben über Neustarts und offline vollständig verfügbar.
- Der digitale Bogen kann durch Antippen einer Fähigkeit oder Begabung Proben ausführen, LP und GBP aktualisieren und die letzten Änderungen nachvollziehbar darstellen.
- Freie Würfe sowie Initiative und Waffenwürfe funktionieren vollständig offline und zeigen alle Einzelergebnisse und Modifikatoren an.
- Die Kurzregeln sind offline durchsuchbar. Hilfen im Editor, Spielbogen und Würfeldialog führen zum einschlägigen Regelabschnitt.
- Der A4-PDF-Bogen enthält den vollständigen Charakter einschließlich Porträt, Werten und Inventar und ist auch bei längeren Texten lesbar.
- Ein exportiertes Charakterpaket lässt sich auf einem anderen Gerät importieren. Identität, Porträt, Fähigkeiten, Inventar und Spielzustand bleiben erhalten.

Optionale spätere Funktionen sind KI-Porträts, Avatar-Editor, Cloud-Synchronisation, Setting-Pakete und gemeinsamer Kampagnenbetrieb.

## Offene Entscheidungen für die gemeinsame Planung

- Kampagnen: nur lokale Gruppierung und Sitzungsnotizen, erweiterte Spielleitungsfunktionen oder zunächst zurückstellen?
- Welche Art von Setting-Vorlagen wünschen wir uns? Etwa universell, historische und moderne Abenteuer oder Fantasy und Science-Fiction.
- Soll der visuelle Stil eher einem modernen Rollenspiel-Dossier, einem Buch mit Illustrationen oder einem neutralen digitalen Charakterbogen entsprechen?
- Die erste App-Version rundet die kritischen W100-Intervalle auf ganze Würfelflächen nach unten und behandelt 1 und 100 immer kritisch. Die widersprüchliche 3%-Beispielgrenze des PDFs ist entsprechend dokumentiert.

## Quellen

- How to be a Hero e. V. und Wiki-Community, HTBAH-Regelwerk, PDF-Fassung vom 21. Dezember 2026, insbesondere Kapitel Begabungen, Fähigkeiten, Lebenspunkte, Geistesblitzpunkte, Vor- und Nachteile, Rechnerische Charaktererstellung, Würfe & Proben, Kampf sowie der Standardbogen auf S. 31. Das PDF nennt CC BY-NC-SA 4.0 für die Wiki-Texte. Quelle und Lizenz werden bei einer Weitergabe von übernommenen Wiki-Inhalten berücksichtigt.
- [D&D Beyond – öffentlicher Character Builder](https://www.dndbeyond.com/play/characters/build), im Browser am 22. Dezember 2026 untersucht.
- [D&D Beyond – Produktübersicht](https://www.dndbeyond.com/en/players), im Browser am 22. Dezember 2026 untersucht.
