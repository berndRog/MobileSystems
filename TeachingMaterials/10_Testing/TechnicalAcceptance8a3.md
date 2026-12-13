# AP 8a.3 – Projektübergreifende technische Gesamtabnahme

**Merge nach `master` aus technischer Sicht empfohlen.**

**18 erfolgreiche Debug-Builds** einschließlich des separaten Shared-Builds. Die frisch belegten Unit-Ergebnisse lauten **1335 / 1335 / 0 / 0**, die Android-Ergebnisse **232 / 228 / 0 / 4** (JUnit-Fälle / OK / Fehler / Skips). JUnit-Fälle schließen Skips ein. Erfolgreiche und fehlgeschlagene Fälle entsprechen den ausgeführten, unübersprungenen Tests.

## Ausgangsstand und Testumgebung

`develop/navigation3` und der lokale Remote-Tracking-Ref `origin/develop/navigation3` standen auf `b19d27aa`. Die einzige Abweichung im versionierten Bestand gegenüber diesem Commit war zu Beginn die abgenommene Android-Testdatei `A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt`. Ihre SHA-256 `9e36c4507eecd683450308cdc91f5dffa799005512a158d17bb5c37017ebf20f` stimmt mit AP 8a.2 überein. Die vier vorhandenen Berichts- und Nachweisdateien aus AP 8a.1 und AP 8a.2 wurden per SHA-256 erfasst und verglichen. Beide ZIP-Dateien waren lesbar. Die historische Abnahme AP 7b.4 diente zur Einordnung der geprüften Shared-Komponenten. [AP 7b.4](../03_Navigation3/SharedNavigationValidation7b4.md) · [AP 8a.1](NavigationTestStabilityAnalysis8a1.md) · [AP 8a.2](NavigationTestStabilityValidation8a2.md)

| Merkmal | Beobachtung |
|---|---|
| Gerät | Ein vorhandener AVD `Pixel_10` (`emulator-5554`, ARM64), Android 17 / API 37.2 |
| Display und Eingabe | 1080 × 2424 px, 420 dpi, Hochformat, Gboard, Gestennavigation, `show_ime_with_hard_keyboard=0` |
| Systemanimationen | Window, Transition und Animator jeweils 1.0 |
| Toolchain | Gradle Wrapper 9.9.2, vorhandenes Corretto JDK 21 über `JAVA_HOME`, AGP 9.5.3, `AndroidJUnitRunner` |

Geräte- und Projekteinstellungen entsprechen dem vorhandenen Stand. Die 13-Läufe-Matrix aus AP 8a.2 war kein Teil dieser Abnahme. A5_02 lief hier als vollständige Android-Suite.

## Befehle und Laufzeiten

Hauptbefehl `bash scripts/runDebugChecks.sh`. Das Skript ruft nacheinander `assembleDebug.sh`, `testDebugUnitTest.sh` und `connectedDebugAndroidTest.sh` auf. Die Applikationen werden über ihre jeweiligen Gradle-Builds geprüft. Shared-Tests laufen als `:Shared:`-Tasks über den vorhandenen A2_01-Build.

| Phase des Hauptskripts | Dauer (HH:MM:SS) | Status |
|---|---:|---|
| `assembleDebug.sh` | 00:00:56 | OK |
| `testDebugUnitTest.sh` | 00:01:30 | OK |
| `connectedDebugAndroidTest.sh` | 00:10:14 | OK |

Hauptlauf (Start / gemessene Prozesslaufzeit / Exit-Code) **2026-12-13T15:05:07+01:00 · 760.795 s · Exit 0**. Summe der gemessenen Prozesslaufzeiten für Hauptlauf und ergänzende Gradle-Aufrufe **770.848 s**. Die Differenz zur Zeit zwischen Start und Bericht entsteht durch Auswertung und Beweissicherung. Der ursprüngliche Skriptordner für lokale Rohdaten lautet `logs/debug-checks-20261213-150507-1Kjh93`.

Die folgenden zusätzlichen Aufrufe prüfen den eigenständigen Shared-Task oder die im Hauptlauf wiederverwendeten beziehungsweise noch ausstehenden Testaufgaben. In die Abnahmesumme geht pro Testsuite nur die tatsächliche Ausführung ein.

| Modul | Art | Anlass | Befehl | Dauer (s) | Exit | Taskstatus |
|---|---|---|---|---:|---:|---|
| Shared | build | separate Shared build | `./gradlew -p A2_01_Count :Shared:assembleDebug --console=plain` | 2.638 | 0 | UP-TO-DATE |
| A5_02_UsedCarsRoom3 | unit | UP-TO-DATE | `./gradlew -p A5_02_UsedCarsRoom3 :testDebugUnitTest --console=plain --rerun` | 7.415 | 0 | ausgeführt |

## Ergebnisse je Modul

Die beiden Zahlenblöcke folgen jeweils der Reihenfolge **Tests / OK / Fehler / Skips**. Ein Statuswechsel zeigt zuerst den Taskstatus im Hauptlauf und danach den zusätzlichen Aufruf.

| Modul | Debug-Build | Unit | Unit-Task | Android | Android-Task |
|---|---|---:|---|---:|---|
| Shared | OK (UP-TO-DATE) | 203/203/0/0 | ausgeführt | 55/55/0/0 | ausgeführt |
| A2_01_Count | OK | 1/1/0/0 | ausgeführt | 1/1/0/0 | ausgeführt |
| A2_02_Layout | OK | 0/0/0/0 | NO-SOURCE | 1/1/0/0 | ausgeführt |
| A2_03_TextField | OK | 6/6/0/0 | ausgeführt | 1/1/0/0 | ausgeführt |
| A2_04_LazyColumn | OK | 4/4/0/0 | ausgeführt | 1/1/0/0 | ausgeführt |
| A3_01_Material | OK | 20/20/0/0 | ausgeführt | 0/0/0/0 | NO-SOURCE |
| A3_02_EffectHandling | OK | 29/29/0/0 | ausgeführt | 3/3/0/0 | ausgeführt |
| A3_03_Navigation | OK | 37/37/0/0 | ausgeführt | 14/14/0/0 | ausgeführt |
| A3_04_SwipeGestures | OK | 36/36/0/0 | ausgeführt | 6/6/0/0 | ausgeführt |
| A3_05_SwipeDeleteUndo | OK | 30/30/0/0 | ausgeführt | 5/5/0/0 | ausgeführt |
| A4_01_ImagePicker | OK | 82/82/0/0 | ausgeführt | 19/19/0/0 | ausgeführt |
| A4_02_CameraXPermissions | OK | 12/12/0/0 | ausgeführt | 8/8/0/0 | ausgeführt |
| A5_01_PeopleRoom3 | OK | 112/112/0/0 | ausgeführt | 20/20/0/0 | ausgeführt |
| A5_02_UsedCarsRoom3 | OK (UP-TO-DATE) | 237/237/0/0 | UP-TO-DATE → ausgeführt | 28/28/0/0 | ausgeführt |
| A5_10_PeopleRetrofit | OK | 132/132/0/0 | ausgeführt | 22/22/0/0 | ausgeführt |
| A5_11_NewsApiRetrofit | OK | 57/57/0/0 | ausgeführt | 19/17/0/2 | ausgeführt |
| A5_12_NewsApiPagingRetrofit | OK | 80/80/0/0 | ausgeführt | 21/19/0/2 | ausgeführt |
| A5_13_UsedCarsRetrofit | OK | 257/257/0/0 | ausgeführt | 8/8/0/0 | ausgeführt |

Test-Tasks mit `UP-TO-DATE` oder `FROM-CACHE` im Hauptlauf: `A5_02_UsedCarsRoom3` (unit, UP-TO-DATE). Die Abnahmesumme stützt sich auf die neuen XML-Dateien nach tatsächlicher Ausführung. Ein aktueller Build-Task darf vorhandene Outputs nutzen.

`NO-SOURCE`: A2_02_Layout unit, A3_01_Material android. Der Android-Runner erkennt fehlende Kotlin- oder Java-Testquellen im jeweiligen Android-Testquellverzeichnis. Bei Unit-Tests ist `NO-SOURCE` der Gradle-Taskstatus. Das sind keine Skips einzelner Methoden.

### Skips einzelner Testmethoden

- A5_11_NewsApiRetrofit · `validKey_realResponseIsDeserializedAndMapped` · org.junit.AssumptionViolatedException: Live NewsAPI tests disabled; pass runNewsApiLiveTests=true explicitly.
- A5_11_NewsApiRetrofit · `invalidKey_http401RetainsCauseAndResolvesLocalizedMessage` · org.junit.AssumptionViolatedException: Live NewsAPI tests disabled; pass runNewsApiLiveTests=true explicitly.
- A5_12_NewsApiPagingRetrofit · `validKey_realResponseIsDeserializedAndMapped` · org.junit.AssumptionViolatedException: Live NewsAPI tests disabled; pass runNewsApiLiveTests=true explicitly.
- A5_12_NewsApiPagingRetrofit · `invalidKey_http401RetainsCauseAndResolvesLocalizedMessage` · org.junit.AssumptionViolatedException: Live NewsAPI tests disabled; pass runNewsApiLiveTests=true explicitly.

## Abnahmekriterien für A5_02 und Shared

Die folgenden Zuordnungen stammen aus den aktuellen Android-XML-Berichten. Die technische ViewModelStore-Prüfung in Shared ergänzt die fachlichen Visit- und Entwurfsprüfungen in A5_02.

- **Save mit IME, Listenrückkehr und Snackbar-Geometrie** (A5_02_UsedCarsRoom3) 2/2 bestanden. `allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar`, `validationSnackbarRemainsAboveKeyboardOnPersonForm`.
- **Person → Car → Person und unabhängige Stacks** (A5_02_UsedCarsRoom3) 3/3 bestanden. `personToCarAndBackKeepsThePersonDraftInItsOriginalHistory`, `personToCarReturnsToItsPerson_withoutTouchingCarsOrTestDrives`, `systemBackFromOtherRootsRevealsTheEntirePeopleHistory_andKeepsTheThirdStack`.
- **Predictive Back und System Back** (A5_02_UsedCarsRoom3) 2/2 bestanden. `predictiveBackCanBeCancelledAndCompletedInAllSections`, `systemBackCancelsCreateFormsInAllSections`.
- **State Restoration** (A5_02_UsedCarsRoom3) 4/4 bestanden. `selectedPeopleKeySurvivesActualSaveableStateRestore`, `selectedCarsKeySurvivesActualSaveableStateRestore`, `selectedTestDrivesKeySurvivesActualSaveableStateRestore`, `factoryRestoresAllThreeHistoriesTheirOwnersAndCrossFeatureVisits`.
- **Visit-/Owner-Guards, verspätete Callbacks, Busy und Closing** (A5_02_UsedCarsRoom3) 4/4 bestanden. `oldPersonVisitCannotCloseReopenedVisit_duringOverlappingTransitions`, `lateCarClosingFromPeopleCannotPopTheSameCarInCarsHistory`, `savingKeepsToolbarsVisible_withoutBottomBar_andBlocksBackInAllDetails`, `oldVisitsOfEveryEntityAreRejected_andRestoredCurrentVisitsCanClose`.
- **ViewModelStore und Zustand verdeckter Entries** (Shared) 3/3 bestanden. `hiddenStackRetainsItsViewModelStoreSaveableStateAndScroll_afterRepeatedTabSwitches`, `coveredEntryRestoresItsStateAfterPop_andOnlyPoppedViewModelIsCleared`, `thirdHistoryKeepsItsDecoratorsWhileOnlyPeopleAndCarsAreDisplayed`.

## Fehlerbefund und technische Risiken

Kein Build-, Test- oder Berichtsfehler im Hauptlauf oder in den Ergänzungsaufgaben.

Die Reichweite der Abnahme ist der vorhandene Pixel_10 mit der geprüften Android-/IME-Konfiguration. Der Test für State Restoration prüft Saveable State mit den tatsächlichen App-Keys. Vollständiger Process Death und andere IME-Varianten bleiben außerhalb des nachgewiesenen Umfangs. Der optionale Live-API-Vertrag wird nur bei aktiviertem Opt-in geprüft.

Die Testdaten und Taskstatus sind dauerhaft im [Nachweisarchiv](TechnicalAcceptanceEvidence8a3.zip) gesichert. SHA-256 `408acb127610d6c2613003db03eebe3b060da195d88e9e3cd8cfb4d04b0a1ca8`. Das Archiv enthält das Original-Journal, die XML-Snapshots, die Ergebnisse der Zusatzaufrufe und relevante Logauszüge.

## Git-Abschluss

`git status`, `git diff --stat`, `git diff --check`, `git diff --name-only` und `git log -3 --oneline` wurden ausgeführt. Die Prüfsummen aller bei Beginn erfassten Dateien und die Liste der versionierten Änderungen wurden erneut verglichen. Die Quell- und Testdateien einschließlich des abgenommenen AP-8a.2-Tests entsprechen dem Ausgang des Arbeitspakets. Die 17 versionierten Gradle-Verzeichnissymlinks stimmen mit den Linkzielen in `b19d27aa` überein. Neu im Git-Status sind nur dieser Bericht und der kompakte Nachweis. Die Rohdaten des Skripts liegen im bereits lokal ausgeschlossenen Verzeichnis `logs/`. HEAD bleibt bei `b19d27aa`, der Branch bei `develop/navigation3`. Commit, Push, Merge und Tag bleiben der ausdrücklichen Freigabe vorbehalten.
