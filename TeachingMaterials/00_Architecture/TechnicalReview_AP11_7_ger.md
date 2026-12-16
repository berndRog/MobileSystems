# Prüfbericht AP 11.7 – Unabhängige technische Prüfung von A5_01_PeopleRoom3

- **Prüfer:** Claude Code (unabhängige Prüfung der Implementierung aus AP 11.6 / 11.6a)
- **Datum:** 16.12.2026
- **Branch / HEAD:** `develop/simplified` / `418e35be`
- **Ergebnis:** Positive technische Abnahme empfohlen. Keine Abnahmehindernisse.

Build und alle 284 Tests laufen grün. Der Produktivcode stimmt mit dem
freigegebenen Entwurf überein. Während der Prüfung wurde keine versionierte
Datei geändert.

---

## 1. Git-Ausgangsstand

| Angabe | Erwartet | Tatsächlich |
|---|---|---|
| Branch | develop/simplified | develop/simplified ✓ |
| HEAD | 418e35be | 418e35be ✓ |
| Remote | add7e2db | add7e2db, 2 Commits voraus und 0 zurück ✓ |
| Referenz | 33828162, Tag editor-v1-accepted-2026-12-15 | Branch und Tag zeigen beide auf 33828162 ✓ |
| Arbeitsbaum | Pilot nicht committet | 48 Einträge, alle unter `A5_01_PeopleRoom3/` ✓ |

- **Seit V1 nur Dokumentation:** Zwischen V1 und HEAD haben sich nur
  Dokumentationsdateien geändert: AGENTS.md, CLAUDE.md und TeachingMaterials.
- **Shared unverändert:** Shared ist im Arbeitsbaum und gegenüber V1 identisch.
- **Keine fremden Dateien:** Außerhalb von A5_01 gibt es keine neuen Dateien.
- **Codex-Bericht:** Den Bericht von Codex zu AP 11.6 / 11.6a habe ich im
  Repository nicht gefunden. Zum Vergleich dienen deshalb die Werte aus dem
  Auftrag.
- **Stash:** Es gibt einen Stash-Eintrag, der schon vor meiner Prüfung
  bestand. Ich habe ihn nicht angefasst.

## 2. Unabhängige Build- und Testergebnisse

**Umgebung:** Gradle 9.9.4, Kotlin 2.4.21, JVM 21 (Corretto). Als Gerät diente
die AVD **Pixel_10** (emulator-5554) mit **Android 17 / API 37** und
Gestennavigation.

| Kommando (in `A5_01_PeopleRoom3`) | Ergebnis |
|---|---|
| `./gradlew assembleDebug` | BUILD SUCCESSFUL. 3 Tasks ausgeführt, 76 UP-TO-DATE. Das war ein inkrementeller Build. |
| `./gradlew compileDebugKotlin --rerun compileDebugUnitTestKotlin --rerun compileDebugAndroidTestKotlin --rerun` | BUILD SUCCESSFUL. Neu kompiliert, um alle Compiler-Warnungen zu sehen. |
| `./gradlew testDebugUnitTest --rerun :Shared:testDebugUnitTest --rerun --continue` | BUILD SUCCESSFUL. Beide Test-Tasks wurden **ausgeführt**, kein UP-TO-DATE und kein Cache. |
| `./gradlew connectedDebugAndroidTest` | BUILD SUCCESSFUL in 1 min 49 s. Der Task ist nicht cachebar und lief vollständig. |

| Testbereich | Bestanden | Fehlgeschlagen | Übersprungen | AP 11.6 |
|---|---:|---:|---:|---:|
| Pilot-Unit-Tests (14 Klassen) | 60 | 0 | 0 | 60 ✓ |
| Pilot-Android-Tests | 21 | 0 | 0 | 21 ✓ |
| Shared-Unit-Tests (32 Klassen) | 203 | 0 | 0 | 203 ✓ |
| **Gesamt** | **284** | 0 | 0 | 284 ✓ |

Die Zahlen stammen aus frisch geschriebenen JUnit-XML-Dateien.
`predictiveBackKeepsOneHostOnCancelAndCompletion` lief tatsächlich mit
Gestennavigation und wurde nicht per `Assume` übersprungen.

**Warnungen:**

- **Produktivcode:** Der App-Produktivcode erzeugt keine Warnung.
- **App-Tests:**
  - `validation/.../AppNavigationTest.kt:512`: unbenutzter Rückgabewert von `invoke`.
  - `validation/.../PersonRepositoryTest.kt:99`: unbenutzter Rückgabewert von `invoke`.
  - `NavigationRestorationTest.kt:20`: veraltetes `createComposeRule`.
- **Shared:** Es gibt nur Warnungen, die schon vorher bestanden. Ein Beispiel
  ist `IVideoMediaStore.kt:24` mit „Unused return value of runCatching“.
- **Gradle:** Es gibt allgemeine Deprecation-Hinweise.

## 3. Prüfung der Architekturkonformität

Ich habe die 14 vollständigen Kotlin-Dateien aus dem Entwurf automatisch mit
dem Arbeitsbaum verglichen. **Alle 14 Dateien sind Zeichen für Zeichen
identisch.**

| Prüfpunkt | Befund |
|---|---|
| EditorMode | Enum mit 5 Zuständen ✓ |
| PersonUiState | `@Immutable`-Data-Class. Der `MutableStateFlow` ist privat, nach außen geht nur `asStateFlow()` ✓ |
| PersonForm | Einzige Quelle der Formularwerte und des Bildpfads ✓ |
| `isFinished` | Privat und monoton. Cancel setzt ihn sofort, ein Save-Erfolg setzt ihn vor `Saved` ✓ |
| Repository und Use Cases | Direkte Repository-Aufrufe. Die drei `PersonUc*`-Klassen und ihre Bindings sind entfernt ✓ |
| Bildsession | Keine Bildsession, keine automatische Bildbereinigung, keine neue Startkoordination. Keine Verweise auf `ImageEdit` oder `BackReason` in `src/` ✓ |
| ReadModel | Reaktiver Room-Flow mit `catch`, Cancellation wird weitergeworfen. `PeopleViewModel` verwendet ein gewöhnliches `collect` ✓ |
| Adapter | Scaffold, TopAppBar und SnackbarHost liegen im `PersonAdapter` ✓ |
| Navigation | `Saved` und `Cancelled` werden in `PopReason.SAVE` / `PopReason.CANCEL` übersetzt. Dabei gilt `navigateBack(from = key, …)` ✓ |
| Shared | Unverändert, keine neue Infrastruktur ✓ |
| Koin | DAO, Repository, ReadModel, Validator und zwei ViewModels mit Effect-Qualifiern. Die `IImageEdit`-Factory bleibt im Shared-Modul, wird aber nicht aufgelöst ✓ |
| Seed | Kein `KoinComponent`. Feste Dateinamen aus den Personen-IDs. `getOrThrow()` begrenzt die Bildfehler ✓ |
| PersonCard | `"$fullName"` wurde zu `fullName` korrigiert ✓ |

- **Coroutine-Konstrukte:** `PersonViewModel` und `PeopleViewModel` enthalten
  kein `try`, `catch`, `finally`, `ensureActive` oder `UNDISPATCHED`. Im
  gesamten `src/main` steht kein `try` und kein `finally`.
- **ensureActive in SeedDatabase:** Die Datei enthält zwei Aufrufe. Der in der
  Schleife (Zeile 26) ist begründet, denn die Schleife ruft `step()` ohne
  Suspension auf. Der zweite (Zeile 39) steht nach der Schleife und hat kaum
  zusätzlichen Nutzen. Die Datei ist gegenüber V1 unverändert, deshalb ist das
  nur ein Punkt für später.
- **Result-Verträge:**
  - Das Repository verpackt Fehler mit `resultOf`.
  - Die DAO-Fakes werfen Exceptions. Damit prüfen sie die Result-Grenze des
    Repository.
  - `FakePersonRepository`, `RecordingRepository` und `EmptyRepository`
    liefern immer ein `Result` und werfen nicht.
  - Die ReadModel-Fakes senden `Result.failure`. Alle Fakes halten damit den
    Vertrag ein.

## 4. Quantitativer Vergleich mit V1

Messmethode: eigener Lexer. Er zählt Zeilen mit mindestens einem Kotlin-Token
und lässt Kommentare, auch verschachtelte, sowie Leerzeilen weg. Strings werden
dabei richtig behandelt. Gemessen habe ich dieselben 22 Pfade wie im
Messumfang (plus der historische Bereinigungsposten mit 0). V1 stammt per
`git show` aus 33828162.

| Messgröße | V1 | Codex | Unabhängige Messung |
|---|---:|---:|---:|
| App-Messumfang | 1.376 | 1.011 | **1.011** ✓ |
| PersonViewModel | 245 | 146 | 146 ✓ |
| PeopleViewModel | 131 | 91 | 91 ✓ |
| PersonAdapter / PersonScreen | 213 / 130 | 129 / 195 | 129 / 195 ✓ |
| Adapter und Screen zusammen | 343 | 324 | 324 ✓ |
| PersonRepository | 44 | 28 | 28 ✓ |
| appModules | 155 | 74 | 74 ✓ |
| Klassen / Interfaces | 25 / 7 | 18 / 5 | 18 / 5 ✓ |

Die Reduktion beträgt **−365 Zeilen bzw. −26,5 %**. Sie ist bestätigt.

Weitere Einzelwerte (V1 → aktuell): EditorMode 14 → 8, PersonUiState 24 → 9,
PersonIntent 15 → 15, PersonEffect 12 → 6, IPersonRepository 8 → 8,
IPersonDao 35 → 25, AppNavigation 96 → 99, MainApplication 43 → 43,
Seed 73 → 68, MainActivity 21 → 21, Use Cases 18 / 18 / 35 → 0,
PersonReadModel 25 → 25, IPersonReadModel 5 → 5, effectModule 16 → 16.

- **Abweichung zur Tabelle im Architekturdokument:** Abschnitt 12 nennt 141,
  94, 100 und 1.010 Zeilen. Das Dokument sagt selbst, dass diese Werte den
  Stand vor den abschließenden Anpassungen aus AP 11.6 zeigen. Die Codeblöcke
  im Dokument sind dagegen schon aktualisiert. Die Abweichung beträgt +5
  (PersonViewModel), −3 (PeopleViewModel) und −1 (AppNavigation). Das Dokument
  ist nur in 418e35be versioniert, deshalb kann ich die Herkunft nicht genauer
  zurückverfolgen. Die Tabelle sollte in AP 11.7k aktualisiert werden.
- **Shared:** Shared ist gegenüber V1 byte-identisch. Die 891 Zeilen aus dem
  Dokument gelten also weiter. Die genaue Liste der 21 Dateien ist nicht
  festgehalten. Darum habe ich nur zur Orientierung gemessen: Der gesamte
  Shared-Produktivcode hat 81 Dateien und 3.450 Codezeilen.

## 5. Bewertung der Kurstests

18 Kurstests, davon 16 Unit-Tests und 2 Android-Tests:

| Lernziel | Abdeckung |
|---|---|
| Mapping | `PersonFormMappingTest` (4) ✓ |
| Validierung | `rejectsSaveWithoutLastName` über das ViewModel ✓ |
| DAO | `insert_returnsSQLiteRowId…` und `update_existingPerson…` ✓ |
| Repository | 3 Tests mit Erfolg, Konflikt-Failure und null ✓ |
| ViewModel | `PersonEditorCourseTest` (6) ✓ |
| Result-Verarbeitung | `keepsTheFormAfterAnExpectedSaveFailure` und `create_existingId_returnsFailure…` ✓ |
| Compose | `retryIsVisibleAndSendsAnIntent` und `GalleryImageIntegrationTest` ✓ |
| Reaktive Room-Liste | `observesTheUpdatedRoomProjection` mit echtem Room ✓ |
| **Navigation 3** | **Kein Kurstest vorhanden** ✗ |

**Empfehlung:** `createThenCancelReturnsToList` in den Kursteil
**verschieben**, nicht kopieren. Danach gibt es 19 Kurstests und
62 Validierungstests.

- **Eignung:** Der Testinhalt hat 5 Zeilen und ist gut verständlich. Er zeigt,
  dass Cancel zur Liste zurückführt und nichts schreibt.
- **Umsetzung:** Die bisherige Testklasse ist für Studierende zu komplex. Sie
  schaltet Verhalten über `TestName` um, nutzt `LocalAccessibilityManager` und
  einen eigenen `ProviderHarness`. Der Test sollte deshalb in eine eigene
  schlanke Klasse kommen, z. B. `ui/navigation/AppNavigationCourseTest`. Diese
  braucht nur ein Koin-Testmodul mit Fake-Repository und Fake-ReadModel sowie
  die Hilfsfunktionen `openCreate` und `awaitList`.

## 6. Vollständige Klassifikation der Validierungstests

**K** = in A5_01 behalten · **S** = nach Shared verlagern · **R** = redundant,
entfernen · **G** = harmloser Grenzfall, entfernen · **Kurs** = in den
Kursteil verschieben

### Unit-Tests (44)

| Testklasse | Testname | Prüfziel | Relevante Fehlerfolge | Empf. | Begründung |
|---|---|---|---|---|---|
| SeedDatabaseTest | firstCreation_persistsOriginalPersonSeed | 26 Beispielpersonen korrekt gespeichert | Falsche Beispieldaten, z. B. ein falsches `bindNull` | **K** | Seed und SQL-Binding sind Aufgabe der App |
| SeedDatabaseTest | closeAndReopen_doesNotRepeatSeed | Kein zweiter Seed beim Öffnen | Doppelte Daten oder Absturz | **K** | Prüft die Wahl `onCreate` statt `onOpen` |
| SeedDatabaseTest | repeatedOpenRequests_doNotInsertAdditionalData | Mehrfaches Öffnen | – | R | Room-Garantie, durch closeAndReopen abgedeckt |
| SeedDatabaseTest | allTablesCleared_stayEmpty… | Kein Seed nach `clearAllTables` | – | R | Room-Garantie für `onCreate` |
| SeedDatabaseTest | deletedPerson_isNotRestored | Keine Wiederherstellung gelöschter Personen | – | R | Nur bei einer anderen, hypothetischen Implementierung relevant |
| SeedDatabaseTest | insertFailure_rollsBackSchemaAndSeed… | Rollback der Erstellungstransaktion | – | R | Room-Transaktionsgarantie. Der Fehler kommt von einem Test-Trigger, nicht vom Seed-Code |
| SeedDatabaseTest | failedCreation_canBeRetried… | Neuer Versuch derselben Instanz | – | R | Room-Garantie |
| SeedDatabaseTest | cancellation_propagatesAndRollsBack… | Rollback bei Cancellation | – | R | Die Cancellation kommt aus einem fremden Callback. Das `ensureActive` des Seed wird gar nicht ausgeführt |
| SeedDatabaseTest | existingDatabaseWithoutSeedCallback_keeps… | Bestehende Datenbank unverändert | – | R | Room-Semantik von `onCreate` |
| SeedDatabaseTest | existingEmptyDatabase…_isNotSeeded | Leere Datenbank ohne Seed | – | R | Room-Semantik von `onCreate` |
| PersonDaoTest (val.) | insert_existingId_abortsAndKeepsOriginal | Konfliktstrategie ABORT | Mit REPLACE würde ein Create stillschweigend überschreiben | **K** | Die Annotation ist App-Code. Der Kurstest nutzt nur ein Fake-DAO |
| PersonDaoTest (val.) | insertList_returnsUnitAndStoresAllPeople | `insert(List)` | – | R | Die Methode wird im Produktivcode nicht verwendet (siehe Abschnitt 9) |
| PersonDaoTest (val.) | update_missingPerson_returnsZero | `@Update` liefert 0 | – | R | Room-Garantie. Die Zeilenprüfung liegt im Repository bzw. in Shared |
| PersonDaoTest (val.) | delete_existingPerson_returnsOneAndRemovesPerson | Eigenes `DELETE WHERE id` | Falsche Zeile gelöscht | **K** | Selbst geschriebenes SQL, im Kursteil kein Delete-Test |
| PersonDaoTest (val.) | delete_missingPerson_returnsZero | Delete einer fehlenden Zeile liefert 0 | – | R | Room-Garantie |
| PersonRepositoryTest (val.) | updateAndRemove_returnDaoFailuresAsResults | Exception wird zu Failure | Absturz statt Fehlermeldung | **K** | Result-Grenze der verantwortlichen Schicht |
| PersonRepositoryTest (val.) | updateAndRemove_unexpectedRowCounts… | `checkUpdated`/`checkDeleted` bei −1, 0, 2 | Falsches „Gespeichert“ | **S** | Vertrag von `checkDataRows` (Shared). **Dort gibt es keinen Test** |
| PersonRepositoryTest (val.) | writeOperations_rethrowCancellation | Cancellation bei Writes | Cancellation wird verschluckt | **K** | Vereinbarter Vertrag an der Erzeugerschicht |
| PersonRepositoryTest (val.) | create_invalidRowId_returnsFailure | `checkInserted(-1)` | – | **S** | Vertrag von `checkDataRows`. **In Shared nicht getestet** |
| PersonRepositoryTest (val.) | findById_handlesExceptions… | Lesefehler und Cancellation | LoadFailed nicht erreichbar | **K** | Result-Grenze beim Lesen |
| PersonRepositoryTest (val.) | appModule_resolvesRepositoryWithDao | Koin-Binding | Absturz beim Start, sofort sichtbar | R | Triviales Binding, Code-Review genügt |
| PersonReadModelTest | mapsAllFieldsAndPreservesNulls | Listenprojektion aller Felder | Falsche Listenanzeige | **K** | App-Mapping. Der Kurstest prüft nur `fullName` |
| PersonReadModelTest | emitsEmptyAndUpdatedListsInDaoOrder | Emissionen über ein Fake-DAO | – | R | Prüft nur das Fake. Der Kurstest prüft echtes Room |
| PersonReadModelTest | returnsUpstreamFailureAndCompletes | `catch` liefert Failure | Absturz der Liste | **K** | Vereinbarter Architekturvertrag |
| PersonReadModelTest | propagatesCancellation | Cancellation wird weitergeworfen | Cancellation als Fehler angezeigt | **K** | Vertrag an der Erzeugerschicht |
| PersonReadModelTest | canCollectAgainAfterFailure | Neue Collection | – | R | Kalte-Flow-Semantik. PeopleRetryTest prüft das App-Verhalten |
| PersonReadModelTest | collectorCancellation_cancelsUpstream | Upstream wird abgebrochen | – | R | Flow-Garantie |
| PersonReadModelTest | usesInjectedDispatcher | `flowOn` | – | R | Keine fachliche Folge |
| PersonReadModelTest | appModule_resolvesReadModel…Contexts | Dispatcher-Ableitung in Koin | Absturz beim Start, sofort sichtbar | R | Der kombinierte Kontext ist hypothetisch, die Produktion übergibt `Dispatchers.IO` |
| NavigationEffectTest | create_emitsNavigateToWithNullPersonId | Create führt zu NavigateTo(null) | – | R | Abgedeckt durch `openCreate` in mehreren Host-Tests |
| NavigationEffectTest | detail_emitsNavigateToWithPersonId | Detail führt zu NavigateTo(id) | – | R | Abgedeckt durch den Host-Test loadingAndFailure… |
| PersonEditorValidationTest | repeatedSaveWritesTheOriginalSnapshotOnlyOnce | Ein Write mit dem ursprünglichen Snapshot | Doppelter oder falscher Write | **K** | Kernvertrag, mit Gate |
| PersonEditorValidationTest | cancelBlocksSaveBeforeAnyoneConsumesTheEffect | Kein Write nach Cancel | Falsch gespeicherte Daten | **K** | Vertrag des Abschluss-Guards |
| PersonEditorValidationTest | blocksSaveUntilGalleryImportFinishes | Kein Save während des Imports | Falsche Bildreferenz | **K** | Prüft ImportingImage mit Gate |
| PersonEditorValidationTest | failedImportAndCancelKeepThePersistedImageReference | Referenz und Dateien bleiben erhalten | Datenverlust | **K** | Prüft die Bildpersistenz ohne Session |
| PersonEditorValidationTest | committedWriteDoesNotRequireAnEffectCollector | Write ohne Collector | – | R | Der Write ist im Kursteil geprüft. Die Pufferung prüft Shared in `EffectDispatcherTest.emit_buffersTypedEffectUntilACollectorArrives` |
| PersonEditorValidationTest | retryLoadsAfterExpectedFailureButNotAfterNotFound | Retry nur bei Failed | – | R | Der Host-Test loadingAndFailure… deckt Retry ab. NotFound ohne Retry ist harmlos |
| PeopleRetryTest | retryStartsACollectionThatContinuesToObserveUpdates | Liste beobachtet nach Retry wieder | Liste bleibt veraltet | **K** | Normaler Ablauf und vereinbarter Vertrag |
| PeopleConfirmationStringTest | confirmation_formatsOneFullName_inEnglishAndGerman | Text der Ressourcen | – | R | Lint prüft Formatargumente. Keine Folge für Daten |
| PeopleViewModelSwipeTest | requestRemove_dismissedConfirmationKeepsPerson | Kein Delete ohne Bestätigung | **Datenverlust** | **K** | Zentraler Schutz |
| PeopleViewModelSwipeTest | confirmRemove_deletesPersonAndUpdatesState | Delete per ID | Falsche Person gelöscht | **K** | Normaler Ablauf, im Kursteil nicht abgedeckt |
| PeopleViewModelSwipeTest | failedConfirmRemove_emitsErrorAndKeepsPerson | Fehlermeldung beim Delete | Höchstens eine irreführende Meldung, die Liste bleibt korrekt | R | Das Result-Muster ist im Kursteil abgedeckt |
| SnackbarDeleteConfirmationTest | dismissedConfirmation_doesNotInvokeDeleteAction | SnackbarController | – | R | **Shared deckt das ab:** `SnackbarControllerTest.showAction_dismissedCallsOnDismissOnly` |
| SnackbarDeleteConfirmationTest | confirmedSnackbar_invokesDeleteActionExactlyOnce | SnackbarController | – | R | **Shared deckt das ab:** `showAction_actionPerformedCallsOnActionOnly` |

### Android-Tests (19)

| Testklasse | Testname | Prüfziel | Relevante Fehlerfolge | Empf. | Begründung |
|---|---|---|---|---|---|
| AppNavigationTest | systemBackAtRootExitsWithoutRemovingTheListRoot | Back auf der Liste beendet die App | App hängt oder stürzt mit leerem Backstack ab | **S** | Vertrag von `SingleNavDisplay`. `SingleNavigatorTest` prüft nur `onSystemBack`. **Für die Display-Integration gibt es in Shared keinen Test** |
| AppNavigationTest | createThenCancelReturnsToList | Cancel führt zurück, nichts wird geschrieben | – | **Kurs** | Siehe Abschnitt 5 |
| AppNavigationTest | successfulSaveReturnsToListAndSnackbarSurvives… | Save mit Pop und Meldung | Zentraler Ablauf bricht | **K** | Save-Ablauf mit App-Keys |
| AppNavigationTest | deleteConfirmationSnackbarStaysAboveListFab | Snackbar über dem FAB | Nur optisch | R | Dieselbe Prüfung steckt in zwei behaltenen Tests |
| AppNavigationTest | systemBackReturnsFromPersonToList | System Back im Editor | Back funktioniert nicht | **K** | `NavigationBackHandler` im Adapter ist App-Code |
| AppNavigationTest | loadingAndFailureStayBelowTheToolbar_andRetryRestoresTheForm | Bestehende Person öffnen, Ladefehler, Retry | Detailöffnung oder Retry bricht | **K** | Einziger Host-Test für das Öffnen einer bestehenden Person. Die Layoutprüfung ist nur Beiwerk |
| AppNavigationTest | savingOverlayKeepsTheToolbarVisible_andBlocksCancelAndBack | Back während Saving | Visit endet vor dem Write | **K** | Im Auftrag ausdrücklich gefordert |
| AppNavigationTest | oldVisitCannotCloseReopenedPerson_duringOverlappingTransitions | Bindung an das Ziel | – | R | **Shared deckt das ab:** `SingleNavigatorTest.oldVisitCannotCloseReopenedPerson_butItsRestoredCurrentKeyCan`. Ein zweites Cancelled eines alten Visits ist wegen `isFinished` in der Produktion unmöglich |
| AppNavigationTest | queuedMessagesSurviveRapidTransitions_withOneHost | Warteschlange und ein Host | Nur optisch | G | Shared prüft das in `SnackbarControllerTest.multipleMessages_areSerialized…` |
| AppNavigationTest | actionSnackbarSurvivesPushAndPop_andConfirmsOnlyOnce | Swipe, Bestätigung und Delete mit richtiger ID | Falsche Person gelöscht | **K** | Einziger End-to-End-Test für Delete im Host |
| AppNavigationTest | editorSnackbarStaysAboveIme_andFieldsAndButtonsRemainReachable | Insets und IME | Nur optisch | G | Keine Folge für Daten oder Absturz |
| AppNavigationTest | predictiveBackKeepsOneHostOnCancelAndCompletion | Predictive-Back-Geste | Nur optisch | G | Der Abschluss entspricht System Back und ist bereits abgedeckt |
| AppNavigationTest | hostChangeRestartsTheCurrentMessagesTimeout | Snackbar-Dauer | Nur optisch | G | Laut Auftrag nicht nötig. Enthält zudem 4,5 s `SystemClock.sleep` |
| AppNavigationTest | providerUsesConcreteKeysDuringEditorToEditorTransitions | Gleichheit der Keys | – | R | Prüft einen **testeigenen Harness** statt AppNavigation. Ein Wechsel von Editor zu Editor kommt in der App nicht vor. Shared deckt das ab: `SingleNavigationStateTest.activeVisitUsesRestoredValueEquality…` |
| NavigationRestorationTest | productionFactoryRestoresThePeopleRoot | Wiederherstellung des Roots | – | R | Gleich wie der Shared-Test. Der zweite Test enthält dieselbe Prüfung |
| NavigationRestorationTest | productionFactoryRestoresEveryVisitIdentity… | Serialisierung des echten `PersonKey` inkl. `entryId` | Absturz oder falscher Visit nach Wiederherstellung | **K** | Laut AGENTS.md gehört Restoration mit App-Keys in die App |
| SwipeCardTest | swipeStartToEnd_callsDetail | Swipe-Vertrag | Detailgeste ohne Wirkung | **S** | `SwipeCard` liegt in Shared. **Dort gibt es keinen Test**, dafür Kopien in A3_04, A3_05, A4_01 und A5_10 |
| SwipeCardTest | swipeEndToStart_callsDelete | Swipe-Vertrag | Löschgeste ohne Wirkung | **S** | wie oben |
| SwipeCardTest | restoredAnimatedItem_doesNotDeleteAgainWithoutNewSwipe | Kein erneuter Delete nach Undo | In A3_05 (Undo) ein Datenverlust | **S** | In A5_01 wegen der Bestätigung harmlos, aber ein relevanter Shared-Vertrag |

### Shared-Bezug der Shared-relevanten Tests

| A5_01-Test | Shared-Komponente | Vorhandener Shared-Test | Fehlender Vertragstest |
|---|---|---|---|
| updateAndRemove_unexpectedRowCounts… | `checkDataRows.kt` (`checkUpdated`, `checkDeleted`) | keiner | Zeilenzahlen −1, 0, 1, 2 |
| create_invalidRowId_returnsFailure | `checkDataRows.kt` (`checkInserted`) | keiner | RowId −1 und gültige RowId |
| systemBackAtRootExitsWithoutRemovingTheListRoot | `SingleNavDisplay` | `SingleNavigatorTest.systemBackPopsWithCancel_thenReturnsFalse…` (nur Logik) | Back auf dem Root im Display |
| SwipeCardTest (3) | `SwipeCard` | keiner | alle drei Tests |
| oldVisitCannotCloseReopenedPerson… | `SingleNavigator` | `SingleNavigatorTest.oldVisitCannotCloseReopenedPerson_butItsRestoredCurrentKeyCan` | – |
| providerUsesConcreteKeys… | `SingleNavigationState` | `SingleNavigationStateTest.activeVisitUsesRestoredValueEquality…` | – |
| productionFactoryRestoresThePeopleRoot | `SingleNavigationState`-Factory | `SingleNavigationRestorationTest` | – |
| SnackbarDeleteConfirmationTest (2) | `SnackbarController` | `SnackbarControllerTest.showAction_*` | – |
| queuedMessagesSurviveRapidTransitions_withOneHost | `SnackbarController` | `SnackbarControllerTest.multipleMessages_areSerialized…` | – |
| committedWriteDoesNotRequireAnEffectCollector | `EffectDispatcher` | `EffectDispatcherTest.emit_buffersTypedEffectUntilACollectorArrives` | – |

### Zusammenfassung

| | Unit | Android | Gesamt |
|---|---:|---:|---:|
| In A5_01 behalten | 17 | 6 | **23** |
| Entfernen (redundant oder harmloser Grenzfall) | 25 | 8 | **33** |
| Nach Shared verlagern | 2 | 4 | **6** |
| In den Kursteil verschieben | 0 | 1 | **1** |

Erwarteter künftiger Bestand in A5_01:

- **Kurstests:** 19 (16 Unit, 3 Android)
- **Validierungstests:** 23 (17 Unit, 6 Android)
- **Zusammen:** 42 statt 81

In Shared kämen 6 Tests hinzu, dazu die 4 `resultOf`-Tests aus AP 11.7s.

## 7. Empfehlungen für Shared

Keine Änderung in AP 11.7. Für ein späteres Shared-Testpaket:

1. **checkDataRows:** Neuer Vertragstest für `checkInserted`, `checkUpdated`
   und `checkDeleted`. Dafür die beiden Repository-Tests aus A5_01 übernehmen.
2. **SingleNavDisplay:** Back auf dem Root lässt die Activity beenden, ohne den
   Root zu entfernen.
3. **SwipeCard:** Die 3 Tests übernehmen. Die Kopien in A3_04, A3_05, A4_01
   und A5_10 später in einem eigenen Arbeitspaket bereinigen.
4. **resultOf (AP 11.7s):** **Keines der vier Prüfziele ist in Shared direkt
   getestet.**
   - Erfolg, Failure und Cancellation sind nur indirekt über die
     Repository-Tests von A5_01 abgedeckt.
   - Das ähnliche interne `storageResult` hat drei vergleichbare Tests
     (`StorageResultTest`), ist aber eine andere Funktion.
   - **`mapException` ist nirgends getestet.** A5_10 (Repository, ReadModel)
     und A5_11 (`NewsReadModel`) verwenden es aber. `NetworkExceptionMapperTest`
     prüft den Mapper, nicht die Weitergabe durch `resultOf`.
   - Alle vier geplanten Tests sind also nötig. `onFinally` ist ebenfalls
     ungetestet, war aber nicht gefordert.

## 8. Hinweise für AP 11.7k

- **KDoc:** In genau **24 App-Produktivdateien** steht KDoc. Das passt zu den
  24 Dateien aus dem Auftrag.
- **Deutsche Kommentare in Tests:** Diese Testkommentare müssen ins Englische:
  - `AppNavigationTest`
  - `NavigationRestorationTest`, die sogar einen deutschen Didaktik-Block
    enthält, der in Tests nicht vorgesehen ist
  - `SeedDatabaseTest`
  - `PersonReadModelTest`
- **READMEs:** `readme501.md` und `readme501_ger.md` beschreiben noch die
  Bildsession, `IImageEdit`, Save-Use-Cases, Closing, Commit/Discard und
  Session-Lernziele. Betroffen sind u. a. die Zeilen 5, 18–19, 64, 82–88, 115,
  125, 131 und 164 der deutschen Fassung. Beide Dateien brauchen eine
  vollständige Überarbeitung.
- **`BackReason` in Lehrmaterialien:** Erscheint noch in
  `Slides_SharedSingleNavigation_ger.md` (Folien 16 und 19),
  `SharedNavigationCodeExamples.md`, `SharedNavigationMigrationAnalysis10_1_ger.md`,
  `05_Retrofit/CodeExamples.md` und
  `07_ImageHandling/SharedImageHandlingDesign10_2h1_ger.md`. Dort auf `Saved`
  und `Cancelled` umstellen, soweit das A5_01 betrifft.
- **Architekturdokument:** Die Messtabellen in Abschnitt 12 aktualisieren
  (146 / 91 / 99 / 1.011). Die Teststrategie in Abschnitt 13 nach der
  Entscheidung über die Konsolidierung anpassen.

## 9. Abnahmehindernisse und akzeptierte Einschränkungen

**Abnahmehindernisse:** keine.

**Bewusst akzeptierte Einschränkungen**, wie in Entwurf und AGENTS.md
vorgesehen:

- Lokale Bilddateien ohne Referenz bleiben liegen.
- Ein auslaufender Editor kann seinen UiState kurz noch ändern.
- `delayRead` und `delayWrite` (1 s / 2 s) bleiben in den Room-ViewModels. Die
  Regel in AGENTS.md verbietet solche Verzögerungen nur bei REST, und der
  freigegebene Entwurf enthält sie.

**Empfohlene Testkonsolidierung:** siehe Abschnitt 6. Ein Nebeneffekt: Fallen
`oldVisit…` und `provider…Transitions` weg, entfällt auch die Umschaltung des
Testverhaltens über `TestName` in `AppNavigationTest`.

**Aufgaben für spätere Arbeitspakete:**

- `IPersonDao.insert(List)` wird im Produktivcode nicht verwendet, `count()`
  nur in Tests. Beide stehen so im freigegebenen Entwurf; prüfen, ob sie
  entfallen können.
- Das zweite `ensureActive()` in `SeedDatabase` (Zeile 39) prüfen.
- Kleinigkeiten:
  - Den unnötigen Import `kotlinx.coroutines.flow.collect` in
    `PeopleViewModel` entfernen.
  - Die zwei Warnungen „unbenutzter Rückgabewert“ in den Tests beheben.
  - Das veraltete `createComposeRule` ersetzen.
  - Im Kurstest `PersonRepositoryTest` das unnötige Setup mit
    `MainDispatcherRule` und `Alog` entfernen.
  - In `GalleryImageIntegrationTest` das ViewModel nach dem Test freigeben.
- Shared-Tests aus Abschnitt 7 und AP 11.7s ergänzen.

## 10. Technische Abnahmeempfehlung

**Positive technische Abnahme empfohlen.** Alle Abnahmekriterien sind erfüllt:

- Der Build ist erfolgreich.
- Alle 284 aktuell ausgeführten Tests sind grün.
- Die Architektur stimmt Zeichen für Zeichen mit dem Entwurf überein.
- Es gibt keinen fachlich relevanten Fehler.
- Shared und die anderen Projekte sind unverändert.
- Die Messungen sind nachvollziehbar und bestätigt.

Über die Testkonsolidierung und die endgültige Abnahme entscheiden ChatGPT und
Bernd.

## 11. Git-Abschlussstand

- **Stand:** Branch develop/simplified, HEAD 418e35be.
- **Status:** `git status --porcelain` war vor und nach der Prüfung identisch
  (Diff verglichen).
- **Keine Änderungen:** **Während der Prüfung habe ich keine versionierte
  Projektdatei verändert.** Es gab keinen Commit, Push, Merge, Stash oder
  Branchwechsel.
- **Neue Dateien:** Während der Prüfung entstanden nur ignorierte
  Gradle-Build-Ausgaben in `build/` sowie Logs und das Messskript im
  Scratchpad. Nach Abschluss der Prüfung wurde auf ausdrücklichen Wunsch
  dieser Bericht als neue, nicht versionierte Datei angelegt:
  `TeachingMaterials/00_Architecture/TechnicalReview_AP11_7_ger.md`.
- **Emulator:** Den von mir gestarteten Emulator habe ich wieder beendet.
