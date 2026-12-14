# AP 8b.4f – Technische Gesamtabnahme

## Ergebnis und Prüfnachweis

Der Projektverantwortliche hat die technische Gesamtabnahme am **14.12.2026** erfolgreich durchgeführt. Vor dem Prüflauf führte er `scripts/deleteCaches.sh` aus. Der anschließende Lauf von `scripts/runDebugChecks.sh` dauerte von **11:46:46 bis 12:01:06 CET** und endete nach **14:20 Minuten mit Exit-Code 0**. Die Android-Tests liefen laut Gradle auf `Pixel_10(AVD) - 17`. Die vorliegende Dokumentation wertet diesen vorhandenen Lauf aus. [Vollständiges Laufprotokoll](../../logs/debug-checks-20261214-114646-JXLrAT.log) · [Testberichte und Teillogs](../../logs/debug-checks-20261214-114646-JXLrAT/) · [Zusammenfassung](../../logs/debug-checks-20261214-114646-JXLrAT/summary.txt)

| Prüfschritt | Dauer | Ergebnis |
|---|---:|---|
| `assembleDebug.sh` | 02:06 | 17 erfolgreiche App-Debug-Builds |
| `testDebugUnitTest.sh` | 01:44 | 1.335 bestanden, 0 Fehler, 0 Skips |
| `connectedDebugAndroidTest.sh` | 10:30 | 228 bestanden, 0 Fehler, 4 erwartete Skips |
| **Gesamt** | **14:20** | **1.563 bestanden, 0 Fehler, 4 erwartete Skips** |

Die Auswertung gleicht die 36 Modulstatus aus `tests.jsonl` mit den jeweiligen Gradle-Logs und den Testfall-Einträgen aus 209 Unit- und 17 Android-XML-Dateien ab. Die Summen enthalten 1.335 Unit- und 232 Android-Testfälle einschließlich der vier Skips. [Strukturiertes Testprotokoll](../../logs/debug-checks-20261214-114646-JXLrAT/tests.jsonl) · [Unit-XML](../../logs/debug-checks-20261214-114646-JXLrAT/unit/) · [Android-XML](../../logs/debug-checks-20261214-114646-JXLrAT/android/)

## Ergebnisse pro Modul

Die Anzahl in den Testspalten bezeichnet bestandene Testfälle. Jeder Eintrag mit Testfällen stammt aus einem neu ausgeführten Testtask.

| Modul | Debug-Build | Unit bestanden | Android bestanden | Skips |
|---|---|---:|---:|---:|
| `Shared` | In App-Builds ausgeführt | 203 | 55 | 0 |
| `A2_01_Count` | OK, ausgeführt | 1 | 1 | 0 |
| `A2_02_Layout` | OK, ausgeführt | `NO-SOURCE` | 1 | 0 |
| `A2_03_TextField` | OK, ausgeführt | 6 | 1 | 0 |
| `A2_04_LazyColumn` | OK, ausgeführt | 4 | 1 | 0 |
| `A3_01_Material` | OK, ausgeführt | 20 | `NO-SOURCE` | 0 |
| `A3_02_EffectHandling` | OK, ausgeführt | 29 | 3 | 0 |
| `A3_03_Navigation` | OK, ausgeführt | 37 | 14 | 0 |
| `A3_04_SwipeGestures` | OK, ausgeführt | 36 | 6 | 0 |
| `A3_05_SwipeDeleteUndo` | OK, ausgeführt | 30 | 5 | 0 |
| `A4_01_ImagePicker` | OK, ausgeführt | 82 | 19 | 0 |
| `A4_02_CameraXPermissions` | OK, ausgeführt | 12 | 8 | 0 |
| `A5_01_PeopleRoom3` | OK, ausgeführt | 112 | 20 | 0 |
| `A5_02_UsedCarsRoom3` | OK, ausgeführt | 237 | 28 | 0 |
| `A5_10_PeopleRetrofit` | OK, ausgeführt | 132 | 22 | 0 |
| `A5_11_NewsApiRetrofit` | OK, ausgeführt | 57 | 17 | 2 |
| `A5_12_NewsApiPagingRetrofit` | OK, ausgeführt | 80 | 19 | 2 |
| `A5_13_UsedCarsRetrofit` | OK, ausgeführt | 257 | 8 | 0 |
| **Gesamt** | **17 App-Builds** | **1.335** | **228** | **4** |

## Ausführung und Wiederverwendung

Alle 17 App-Tasks `:assembleDebug` und die jeweils eingebundenen `:Shared:assembleDebug`-Tasks wurden neu ausgeführt. Auch alle 17 Unit- und 17 Android-Haupttasks mit Testquellen wurden neu ausgeführt. Das schließt die separaten Shared-Testtasks `:Shared:testDebugUnitTest` und `:Shared:connectedDebugAndroidTest` ein. Die Haupttasks lieferten keine Testberichte aus `UP-TO-DATE` oder `FROM-CACHE`.

Gradle verwendete Ergebnisse einzelner Abhängigkeiten und Vorbereitungstasks wieder. Beispielsweise wurde `:build-logic:compileKotlin` einmal ausgeführt und in 51 weiteren Aufrufen als `UP-TO-DATE` geführt. Die folgende Übersicht zählt alle protokollierten `> Task`-Zeilen je Skript einschließlich der Abhängigkeiten und ihrer Mehrfachaufrufe.

| Skript | Ausgeführt | `UP-TO-DATE` | `FROM-CACHE` | `NO-SOURCE` | Gradle-`SKIPPED` |
|---|---:|---:|---:|---:|---:|
| `assembleDebug.sh` | 1.221 | 262 | 0 | 85 | 30 |
| `testDebugUnitTest.sh` | 268 | 920 | 0 | 57 | 49 |
| `connectedDebugAndroidTest.sh` | 610 | 1.206 | 0 | 84 | 62 |

### Die beiden erwarteten Fälle ohne Testquellen

- **A2_02_Layout, Unit-Tests.** Gradle meldete für `:testDebugUnitTest` den Status `NO-SOURCE`. [Gradle-Teillog](../../logs/debug-checks-20261214-114646-JXLrAT/unit-A2_02_Layout.log)
- **A3_01_Material, Android-Tests.** Das Skript meldete `NO-SOURCE (keine Android-Testquellen)` und startete für das Modul keinen Android-Testtask. [Vollständiges Laufprotokoll](../../logs/debug-checks-20261214-114646-JXLrAT.log#L4109)

### Erwartete Live-NewsAPI-Skips

In **A5_11_NewsApiRetrofit** und **A5_12_NewsApiPagingRetrofit** wurden jeweils `validKey_realResponseIsDeserializedAndMapped` und `invalidKey_http401RetainsCauseAndResolvesLocalizedMessage` aus `NewsApiLiveIntegrationTest` übersprungen. Alle vier XML-Einträge nennen das fehlende explizite Opt-in `runNewsApiLiveTests=true` als Grund. [Android-XML A5_11](../../logs/debug-checks-20261214-114646-JXLrAT/android/A5_11_NewsApiRetrofit/) · [Android-XML A5_12](../../logs/debug-checks-20261214-114646-JXLrAT/android/A5_12_NewsApiPagingRetrofit/)

## Abgleich der Codekopien

**64 vollständige Codekopien aus 58 Quelldateien** stimmen mit dem Arbeitsbaum überein. Alle 64 dokumentierten SHA-256-Prüfsummen wurden über die jeweilige Kotlin-Datei neu berechnet und sind identisch.

| Referenzmodul | Geprüfte vollständige Kopien | Übereinstimmende SHA-256-Prüfsummen |
|---|---:|---:|
| `Shared` | 31 | 31 |
| `A5_01_PeopleRoom3` | 6 | 6 |
| `A5_02_UsedCarsRoom3` | 2 | 2 |
| `A5_10_PeopleRetrofit` | 23 | 23 |
| `A5_11_NewsApiRetrofit` | 2 | 2 |

Die Kopien verteilen sich auf 36 Navigationsbeispiele, 19 Retrofit-Beispiele und neun Beispiele im Architekturvergleich. [Navigation](../03_Navigation3/SharedNavigationCodeExamples.md) · [Retrofit](../05_Retrofit/CodeExamples.md) · [Room und Retrofit](../11_ArchitectureComparison/RoomVsRetrofit.md)

## Arbeitspakete AP 8b.1 bis AP 8b.4f

| Arbeitspaket | Ergebnis |
|---|---|
| **8b.1** | Deutsche Quellcodekommentare in Shared fachsprachlich konsolidiert und zentrales Glossar eingeführt. [Prüfbericht](LanguageConsolidationValidation8b1_ger.md) |
| **8b.2** | Shared fachsprachlich geprüft und Schnittstellenverträge präzisiert. Der abgenommene Stand enthält 137 KDocs. [Review](LanguageConsolidationReview8b2_ger.md) |
| **8b.3** | A5_01_PeopleRoom3 und A5_02_UsedCarsRoom3 sprachlich konsolidiert. Der Anschlussbericht dokumentiert den übernommenen Room-Stand. [Ausgangsstand zu AP 8b.4](LanguageConsolidationValidation8b4_ger.md#ausgangsstand) |
| **8b.4** | A5_10_PeopleRetrofit und A5_11_NewsApiRetrofit fachsprachlich konsolidiert. [Prüfbericht](LanguageConsolidationValidation8b4_ger.md) |
| **8b.4b** | Didaktische Erläuterungen zu MVI, One-Shot Reads, Cancellation, Navigation und Bildoperationen in den Retrofit-Referenzen ergänzt. [Review](DidacticCommentReview8b4b_ger.md) |
| **8b.4c** | 630 zu lange Kommentarzeilen in A5_01, A5_02 und A5_10 für die Live-Lehre umgebrochen. [Prüfbericht](CommentWidthValidation8b4c_ger.md) |
| **8b.4d/e** | A5_11 didaktisch vervollständigt. In Shared und A5_11 wurden 554 zu lange Kommentarzeilen umgebrochen. In den fünf Referenzmodulen wurden 134 Try-Konstruktionen geprüft und angepasst. [Review](DidacticCommentReview8b4de_ger.md) |
| **8b.4f** | Den erfolgreichen vollständigen Lauf aller 17 Apps und Shared anhand der vorhandenen Logs und XML-Berichte dokumentiert. Die vollständigen Referenzkopien und SHA-256-Prüfsummen abgeglichen. |

Die **technische Gesamtabnahme** umfasst alle 17 App-Projekte sowie Shared. Die **sprachliche und didaktische Abnahme** bezieht sich auf die fünf Referenzmodule Shared, A5_01, A5_02, A5_10 und A5_11 und stützt sich auf die vorangegangenen Arbeitspakete. Im Bericht zu AP 8b.4d/e stehen in drei Shared-Zellen der Statistik noch Platzhalter. Für Shared wurden in diesem Arbeitspaket jeweils null KDocs inhaltlich präzisiert, null Kommentare didaktisch bearbeitet und null Lernzielblöcke überarbeitet. [Shared-Statistik zu AP 8b.4d/e](DidacticCommentReview8b4de_ger.md#teil-e--80-zeichen-regel)

## Git-Abschlusskontrolle

Der Branch ist `develop/teaching` mit HEAD `af234d53`. Der lokale Tracking-Stand von `origin/develop/teaching` ist gleichauf. Zu Beginn waren 367 versionierte Dateien geändert und 4 frühere Prüfberichte unversioniert. Durch AP 8b.4f kommt dieser Bericht als fünfter unversionierter Prüfbericht hinzu. Der Vergleich der Dateiinhalte bestätigt den Erhalt der vorbestehenden Änderungen. Der Git-Status weist keine vorgemerkten Änderungen aus. `git diff --check` war erfolgreich. Die Prüflogs liegen im von Git ignorierten Verzeichnis `logs/`.

**Abnahmeergebnis:** Der vom Projektverantwortlichen ausgeführte technische Gesamtlauf ist bestanden und vollständig dokumentiert.
