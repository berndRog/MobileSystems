# AP 7b.2 – Single-Backstack-Navigation in Shared

Stand: 13.12.2026. Geprüfter Arbeitsstand auf Basis von `c525b58c`, Branch `develop/navigation3`; noch kein neuer Commit.

Historischer Prüfbericht AP 7b.2. In AP 7b.4 wurden ausschließlich eingefügte Gesprächs-/Skriptfragmente, doppelte Abschnitte und defekte Verweise entfernt. Die fünf ursprünglichen Tabellen einschließlich aller historischen Testzahlen, Laufzeiten und Exit-Codes bleiben unverändert. Aktuelle Abnahme: [AP 7b.4](SharedNavigationValidation7b4.md).

## Ergebnis und Git-Ausgangspunkt

Der Ausgangsarbeitsbaum war sauber, HEAD und origin/develop/navigation3 standen auf c525b58c. AP 7b.1 war committed. AGENTS.md und die freigegebenen AP-7a-/7b.1-Dokumente wurden vor der Umsetzung gelesen.

Die Single-Navigation ist in Shared zentralisiert. A5_01 und A5_10 enthalten lokal ausschließlich NavigationKeys.kt und comp/AppNavigation.kt. Die Multiple-Projekte A5_02, A5_11 und A5_12 sowie A5_13 bleiben unverändert.

## Implementierte Komponenten und öffentliche API

Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/`.

| Komponente | Öffentliche Schnittstelle / Verantwortung |
|---|---|
| SingleNavigationState | Lesender backStack, isActive(key), lesender popReason; Mutation, Konstruktor und Setter internal |
| rememberSingleNavigationState(startKey: NavKey) | rememberNavBackStack mit explizitem App-StartKey und stabiler State-Identität |
| SingleNavigator | navigateTo(from, destination), navigateBack(from, reason), onSystemBack(), logStack(operation) |
| SingleNavDisplay | navState, onSystemBack, animationDuration, modifier, entryProvider |

Die drei vollständigen Entwürfe wurden ohne Änderungen ihrer Navigationsalgorithmen übernommen. Der vorhandene Bibliotheksvertrag passt. SingleNavDisplay verwendet LocalActivity, die bisherigen Saveable-/ViewModelStore-Decorators, den expliziten Back-Callback sowie die bestehenden Save-/Cancel-/Predictive-Transitionen. Keine Koin-, AppTiming-, Globals- oder fachlichen Abhängigkeiten in Shared.

SingleNavigator verwendet die vorhandenen Shared-internal-Helfer add, remove und logNavigationOperation. Nur der aktive vollständige Visit-Key darf navigieren. Abgewiesene Pops einschließlich Root-System-Back verändern weder Stack noch PopReason. Kein öffentlicher mutable Testzugriff, kein Alias, Wrapper, zusätzlicher BackHandler oder generischer Navigator.

## Entfernte lokale Dateien und Integration

Jeweils in A5_01 und A5_10 unter `src/main/java/de/rogallab/mobile/ui/navigation/` entfernt:

- NavigationState.kt
- Navigator.kt
- BackStackOperations.kt
- comp/AppNavDisplay.kt

AppNavigation verwendet direkt rememberSingleNavigationState(startKey = PeopleKey), SingleNavigator und SingleNavDisplay. AppTiming wird dort per Koin aufgelöst und ausschließlich seine Animationsdauer explizit an das Display übergeben.

EntryProvider, konkrete Keys, Koin-ViewModels, fachliche Callbacks und gemeinsamer Snackbar-State/Controller bleiben lokal. Das Listen-ViewModel bleibt oberhalb der Entries; das Detail-ViewModel bleibt im dekorierten Entry. Die Keys und sämtliche fachlichen ViewModels, Adapter, Persistenz- und Bildkomponenten wurden nicht verändert.

A5_01 behält Room-Flows. A5_10 behält One-Shot Reads, Read/CancelRead, Aktivierung und erneutes Lesen nach Save/Cancel/Delete, Request-Cancellation sowie Serverbilder. Kein fachlicher Read gelangt in Shared. Scaffold, FAB, IME, Camera/Gallery und Closing-/Busy-Guards bleiben bei den Anwendungen.

## Testzentralisierung und erhaltene Prüfziele

Die State- und Navigator-Tests waren in beiden Anwendungen byteidentisch. Die beiden Display-Tests waren ebenfalls identisch. Sie wurden mit technischen serialisierbaren RootKey-/DetailKey-Keys nach Shared übertragen.

| Bisher je App | Jetzt | Prüfziele |
|---|---|---|
| NavigationStateTest | Shared/src/test/.../navigation/single/SingleNavigationStateTest.kt | Initialzustand, stabile unveränderbare Live-Ansicht, Snapshot-Reaktivität, restaurierte Visit-Gleichheit, verdeckte/entfernte Visits |
| NavigatorTest | Shared/src/test/.../navigation/single/SingleNavigatorTest.kt | Push/Pop, SAVE/CANCEL, Root, alte/verdeckte/verspätete Callbacks, System Back, Logging |
| BackStackOperationsTest | Vorhandener Shared/src/test/.../navigation/BackStackOperationsTest.kt | Bereits zentral abgedeckte Root-/Push-/Pop-/Visit-/Logging-Ziele; keine lokale Helper-Kopie mehr |
| AppNavDisplayTest | Shared/src/androidTest/.../navigation/single/SingleNavDisplayTest.kt | Store-/ViewModel-Erhaltung, Saveable State, Scrollposition, verdeckte Komposition, Pop-Freigabe, frischer neuer Besuch |
| NavigationRestorationTest | Zusätzlich Shared/src/androidTest/.../navigation/single/SingleNavigationRestorationTest.kt | Echter Factory-Restore, vollständige Visit-Historie, Guards und flüchtiger PopReason |
| Konstruktorbasierter Root-Fall in A5_10 NavigationKeysTest | Öffentlicher Factory-Root-Fall in App-NavigationRestorationTest und technischer State-Test | Keine Veröffentlichung des internen Shared-Konstruktors für App-Tests |

Zusätzlich prüft Shared mit einem ausdrücklich übergebenen DetailKey als Root die StartKey-Konfiguration und stabile Factory-Identität bei Recomposition. Es bestehen insgesamt 13 Single-Unit-Tests und fünf Single-Android-Tests in Shared. Der bestehende zentrale BackStackOperationsTest bleibt unverändert erhalten. TestKeys liegen in den getrennten Unit-/Android-Source-Sets; Shared kennt keine App-Keys.

### Anwendungsspezifische Integration und modulübergreifende Restoration

In beiden Anwendungen bleibt NavigationRestorationTest mit echten PeopleKey/PersonKey erhalten. Beide Test-APKs haben die tatsächliche öffentliche Shared-Factory ausgeführt. Die Tests stellen Root und vollständige Historie wieder her, prüfen serialisierte entryId-Werte, wertgleiche neue Key-Instanzen, aktive Visits, alte/verdeckte Callbacks und anschließende Navigation.

Der AppNavigationTest-Harness verwendet ebenfalls die öffentliche Factory und SingleNavigator. Er ersetzt keine internen Stack-Elemente mehr. Sein EntryProvider reicht absichtlich wertgleiche kopierte PersonKeys an die Adapter weiter; so bleibt der fachliche Prüfzweck restaurierter Key-Gleichheit erhalten. Der vollständige Saved-State-Restore wird zusätzlich im eigenen Restoration-Test geprüft.

Erhalten und erfolgreich ausgeführt: fachliche Navigationseffekte, Save-/Cancel-Rückkehr, fehlgeschlagenes Save mit Retry in A5_10, Snackbar-Queues/-Actions, IME/FAB-Geometrie, Root-Exit, System Back, abgebrochene/abgeschlossene Predictive-Gesten und One-Shot-Read-Aktivierung ohne zusätzliche Recomposition-GETs.

StateRestorationTester ist kein vollständiger Process-Death-Nachweis.

## Tatsächliche Modulprüfungen

Alle Prüfungen liefen mit vorhandenen Versionen und Testinfrastruktur. **Keine Gradle-Datei, Bibliotheksversion oder projektübergreifendes Build-/Testskript musste geändert werden.**

Der angeforderte Aufruf `./gradlew -p Shared :assembleDebug` wurde versucht und scheiterte nach 2,653 s mit Exit 1: Shared ist kein eigenständiger Gradle-Build und besitzt kein eigenes settings.gradle.kts. Anschließend wurden dieselben Shared-Tasks korrekt im bestehenden A5_01-Build mit `:Shared:` ausgeführt. Diese Aufrufabweichung ist kein Kotlin-/Testfehler und erforderte keinen Strukturumbau.

### Build und tatsächlich ausgeführte Unit-Tests

| Tatsächlicher Befehl | Dauer | Unit-Tests | OK | Fehler | Skipped | Exit |
|---|---:|---:|---:|---:|---:|---:|
| ./gradlew -p A5_01_PeopleRoom3 :Shared:assembleDebug :Shared:testDebugUnitTest :assembleDebug :testDebugUnitTest :assembleDebugAndroidTest :Shared:assembleDebugAndroidTest | 18,004 s gemeinsam | Shared 162; A5_01 112 | 274 | 0 | 0 | 0 |
| ./gradlew -p A5_10_PeopleRetrofit :assembleDebug :testDebugUnitTest :assembleDebugAndroidTest | 8,758 s | A5_10 132 | 132 | 0 | 0 | 0 |
| Gesamt | | 406 | 406 | 0 | 0 | |

Die Unit-Test-Tasks wurden tatsächlich ausgeführt, nicht aus UP-TO-DATE oder Cache übernommen. Andere Tasks waren teilweise UP-TO-DATE: im ersten Gruppenlauf 42 ausgeführt/128 aktuell, im A5_10-Lauf 22/79. Die gemeinsame Laufzeit des ersten Befehls wird nicht künstlich auf einzelne Module oder Tasks aufgeteilt.

### Vollständige Android-Tests auf dem AVD

Gerät: vorhandener AVD Pixel_10, Android 17 (API 37.2), emulator-5554. Für die Prüfungen gestartet; keine neuen AVD-Konfigurationen oder Testverzögerungen.

| Tatsächlicher Befehl | Dauer | Tests | OK | Fehler | Skipped | Exit |
|---|---:|---:|---:|---:|---:|---:|
| ./gradlew -p A5_01_PeopleRoom3 :Shared:connectedDebugAndroidTest | 38,681 s | 43 | 43 | 0 | 0 | 0 |
| ./gradlew -p A5_01_PeopleRoom3 :connectedDebugAndroidTest | 52,299 s | 20 | 20 | 0 | 0 | 0 |
| ./gradlew -p A5_10_PeopleRetrofit :connectedDebugAndroidTest | 64,361 s | 22 | 22 | 0 | 0 | 0 |
| Gesamt | | 85 | 85 | 0 | 0 | |

Die Android-Tests wurden tatsächlich auf dem Gerät ausgeführt. Ein erster erfolgreicher Shared-Lauf mit 42 Tests ging dem ergänzten Factory-Identitätstest voraus; die Tabelle enthält ausschließlich den abschließenden Shared-Lauf mit 43 Tests. Die App-Ergebnisse enthalten jeweils beide echten App-Key-Restoration-Fälle, A5_01 14 und A5_10 16 AppNavigation-Integrationsfälle sowie Gallery-/Swipe-Tests.

Alle Zahlen stammen aus den aktuellen JUnit-XML-Ergebnissen. Es wurden keine historischen AP-7b.1-Testzahlen als aktuelle Ergebnisse übernommen.

## Gemessene Vereinfachungsbilanz

Gezählt sind physische Kotlin-Zeilen einschließlich Kommentaren und Leerzeilen. App-Integrationsdateien, Tests und Lehrmaterialien werden nicht als zusätzliche technische Navigationskomponenten gezählt.

| Technische Produktionsdateien | Vorher | Nachher |
|---|---:|---:|
| Gemeinsame Komponenten in Shared | 3 | 3 |
| Single-Komponenten in Shared | 0 | 3 |
| Lokale Single-Komponenten einschließlich BackStackOperations | 8 | 0 |
| Lokale Multiple-Komponenten einschließlich BackStackOperations | 24 | 24 |
| Gesamt | 35 | 30 |

Technischer Produktionscode: 2.012 → 1.717 Zeilen, **−295 Zeilen**. Einschließlich Keys/AppNavigation aller fünf Anwendungen: 2.971 → 2.686 Zeilen, **−285 Zeilen**; die Differenz entsteht durch explizite AppTiming-/Shared-Verdrahtung.

Navigations-Testquellen in Shared/A5_01/A5_10 einschließlich Fixtures und verbleibender App-Integration: 18 → 16 Dateien, 2.890 → 2.547 Zeilen, **−343 Zeilen**. Acht redundante lokale Testdateien entfallen, sechs zentrale Test-/Fixture-Dateien kommen hinzu. Weniger doppelte Testfälle bedeuten keine entfernten fachlichen Prüfziele; ein zusätzlicher Factory-Identitätstest erweitert die Android-Abdeckung.

Lehrmaterialien sind Dokumentation, keine Produktionsarchitektur. Ihre zusätzliche vollständige Quellcode- und Testdarstellung wird getrennt ausgewiesen.

## Lehrmaterialien und AGENTS.md

Aktualisiert:

- SharedNavigationCodeExamples.md: vollständige tatsächliche Single-Quellen, A5_01-/A5_10-AppNavigation, zentrale technische Tests und echter App-Key-Restoration-Test mit Pfaden und SHA-256.
- SharedNavigationDesign.md, SharedNavigationMigrationPlan.md, SharedNavigationDiagrams.md und Navigation3-README: Single implementiert, Multiple weiterhin Entwurf; aktuelles Komponentendiagramm und aktualisierte Nachfolger-Verweise.
- SourceIndex.md, Retrofit-CodeExamples und SourceReferences sowie RoomVsRetrofit: aktuelle Quellen, Quellcodekopien, Prüfsummen und Persistenzvergleich.
- Englische/deutsche READMEs von Shared, A5_01 und A5_10.

Bestehende historische AP-7a-/7b.1-Laufnachweise bleiben als solche erkennbar. Sie ersetzen keine aktuellen AP-7b.2-Prüfungen.

AGENTS.md enthält zwei freigegebene allgemeine Präzisierungen: Single-Navigation direkt aus Shared ohne lokale Kopien/Wrapper mit eindeutigen Namen und expliziter App-Konfiguration; Backstack-Mutation und PopReason-Setter bleiben intern, fachliche Navigation wird über App-Callbacks angebunden. Keine temporären Migrationsdetails wurden zu dauerhaften Regeln erklärt.

## Git-Abschluss und Freigabeempfehlung

Die Abschlusskontrolle umfasst git status, git diff --stat, git diff --check, git diff --name-only, neue Dateien und git log -1. Der Ausgangsstand wurde vor Änderungen zusätzlich mit Datei-SHA-256 gesichert.

Zulässiger Umfang: Shared, A5_01, A5_10, TeachingMaterials und AGENTS.md. Keine Änderungen an A5_02, A5_11, A5_12, A5_13, Servern, Shared-Persistenz, fachlichen ViewModels, Bild-/Effect-/Scaffold-Implementierungen oder Build-Konventionen. Keine Commits, Pushes oder Branchwechsel.

Die Single-Zentralisierung ist erfolgreich geprüft. **AP 7b.3 wird zur Freigabe empfohlen.** Die drei lokalen Multiple-BackStackOperations-Kopien verbleiben bis zur zugehörigen Navigator-Migration. Bekannte Grenze: Die vorhandene StateRestorationTester-API meldet weiterhin ihre bestehende Deprecation-Warnung; ein Framework-/Test-API-Umbau war nicht Teil dieses Arbeitspakets.
