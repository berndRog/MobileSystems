# AP 8a.1 – Ursachenanalyse instabiler Android-Tests in A5_02

In 13 Geräteläufen wurden 58 Tests ausgeführt. 54 bestanden, vier schlugen fehl. Beide historischen Save-Fehler sind erneut aufgetreten. Der Pfad Person → Car → Person bestand in allen acht Ausführungen. Der Save-Test scrollt ohne Prüfung eines abgeschlossenen IME-Layouts und beobachtet den angenommenen Schreibvorgang erst am Ende. Die Fehlerdaten stützen eine Störung im Ablauf **Fokus → IME-Layout → Scrollen → Touch-Klick**. Die genaue Reihenfolge von Layout und Touch zum Fehlerzeitpunkt bleibt offen. Der Merge nach `master` sollte auf AP 8a.2 und die Gesamtabnahme in AP 8a.3 warten.

## 1. Git-Ausgangszustand und historische Befunde

`develop/navigation3` war sauber. HEAD und der lokale Remote-Tracking-Ref `origin/develop/navigation3` zeigten auf `b19d27aae739379104a61be22cc44188b8a936dd`. HEAD und `088ff8ed` haben dieselbe Tree-ID `af78caa903f8ed7c10494431ab81e8b4b34d98da`. AGENTS.md und die drei Navigationsprüfberichte wurden berücksichtigt. [AP 7b.2](../03_Navigation3/SharedNavigationValidation7b2.md) · [AP 7b.3](../03_Navigation3/SharedNavigationValidation7b3.md) · [AP 7b.4](../03_Navigation3/SharedNavigationValidation7b4.md)

AP 7b.3 dokumentiert einmal den unsichtbaren Save-Button und einmal die fehlende Erfolgsmeldung im isolierten Lauf. Der abschließende Gerätelauf in AP 7b.3 und die AP-7b.4-Abnahme bestanden. Der gemeldete historische „Test Car“-Timeout an Zeile 279 wird hier als separater Ausgangsbefund geführt. Die Tabelle unten enthält ausschließlich AP-8a.1-Daten.

## 2. Testumgebung und Reproduktion

| Merkmal | Beobachtung |
|---|---|
| Gerät | Ein verbundenes Gerät, `emulator-5554`, AVD `Pixel_10`, ARM64 |
| Android und Display | Android 17, API 37.2, 1080 × 2424 px, 420 dpi, Hochformat `ROTATION_0`. Automatische Rotation eingeschaltet, `user_rotation=0` |
| Eingabe | Gboard `com.google.android.inputmethod.latin/.LatinIME`, `show_ime_with_hard_keyboard=0`, Gestennavigation `navigation_mode=2`, Gerätesprachen de-DE und en-US |
| Animation | Systemskalen für Window, Transition und Animator jeweils 1.0. Gradle `animationsDisabled=false`. Fixture simuliert je 10 ms Lesen/Schreiben und hat 10 ms Navigationsanimation, in den beiden Überlappungstests 600 ms |
| Build und Runner | Gradle Wrapper 9.9.2, Corretto JDK 21, AGP 9.5.3, `AndroidJUnitRunner` mit `AndroidJUnit4`. Compose BOM 2026.11.01, UI-Testquellen 1.13.0, Navigation 3 1.2.2, Koin 4.2.2. Kein Orchestrator für diese Läufe |
| Host | `createComposeRule()` aus JUnit4 v2 verwendet eine `ComponentActivity` und setzt `AppTheme { AppNavigation() }` direkt als Inhalt. Die Tests starten daher nicht die Produktions-`MainActivity` mit `enableEdgeToEdge()` und Manifest-`adjustResize` |

Die vorhandene Gerätekonfiguration wurde beibehalten. Die Läufe erfolgten seriell mit `./gradlew -p A5_02_UsedCarsRoom3 :connectedDebugAndroidTest --rerun --console=plain -Pandroid.testInstrumentationRunnerArguments.class=<Selektor>`. Selektor war jeweils die vollqualifizierte Klasse `de.rogallab.mobile.ui.navigation.AppNavigationLayoutTest` mit `#<Methode>` für die Einzelläufe. XML wurde nach jedem Prozess per Dateisignatur auf Aktualität geprüft und vor dem nächsten Lauf kopiert. Alle 13 Instrumentation-Tasks liefen tatsächlich.

| Lauf | Start am 13.12.2026 (CET) | Dauer | Tests | OK | Fehler | Skips | Exit | Befund |
|---|---|---:|---:|---:|---:|---:|---:|---|
| save-01 | 14:26:35 | 29,196 s | 1 | 1 | 0 | 0 | 0 | Bestanden |
| save-02 | 14:27:04 | 5,725 s | 1 | 0 | 1 | 0 | 1 | Save nicht sichtbar (Person) |
| save-03 | 14:27:10 | 21,634 s | 1 | 1 | 0 | 0 | 0 | Bestanden |
| save-04 | 14:27:31 | 21,348 s | 1 | 1 | 0 | 0 | 0 | Bestanden |
| save-05 | 14:27:53 | 21,477 s | 1 | 0 | 1 | 0 | 1 | Erfolgstext fehlt (Person) |
| path-01 | 14:28:14 | 7,896 s | 1 | 1 | 0 | 0 | 0 | Bestanden |
| path-02 | 14:28:22 | 7,255 s | 1 | 1 | 0 | 0 | 0 | Bestanden |
| path-03 | 14:28:29 | 7,452 s | 1 | 1 | 0 | 0 | 0 | Bestanden |
| path-04 | 14:28:37 | 7,239 s | 1 | 1 | 0 | 0 | 0 | Bestanden |
| path-05 | 14:28:44 | 7,642 s | 1 | 1 | 0 | 0 | 0 | Bestanden |
| class-01 | 14:28:52 | 92,361 s | 16 | 16 | 0 | 0 | 0 | Bestanden |
| class-02 | 14:30:24 | 77,015 s | 16 | 15 | 1 | 0 | 1 | Save nicht sichtbar (Person) |
| class-03 | 14:31:41 | 80,547 s | 16 | 15 | 1 | 0 | 1 | Save nicht sichtbar (Car nach Person-Pop) |

`save` bezeichnet `allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar`, `path` bezeichnet `personToCarAndBackKeepsThePersonDraftInItsOriginalHistory`. Das Archiv enthält die 13 unveränderten XML-Berichte, Prozessdaten und ausgewählte TestRunner-, Navigation-, Effect-, IME- und Semantics-Logs. Die vollständigen ursprünglichen Gradle-/Gerätelogs und nach dem Fehler erfasste Screenshots und Dumps liegen lokal im Diagnoseverzeichnis `/var/folders/p6/5l3k_k7x7nx24_kcl9mf8f8h0000gn/T/ap8a1-uebq1xp0`. [Laufnachweise](NavigationTestStabilityEvidence8a1.zip) mit SHA-256 `aa92212abfe14db219462ba9b0fcc0edea9f0f625155026246148b56c9d0c8d4`.

## 3. Testimplementierung und Isolation

Die 16 Methoden liefen in allen drei Klassenläufen in derselben belegten Reihenfolge. Die Tabelle nennt die jeweils relevante Voraussetzung und Prüfung. [AppNavigationLayoutTest](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt)

| Nr. | Methode | Synchronisation und Prüfziel |
|---:|---|---|
| 1 | `allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar` | Drei Editoren mit Texteingabe, Scroll/Anzeige/Touch, Nachrichten- und Listenprüfung, Geometrie, Verschwinden der Snackbar, gemeinsamer Schreibzähler am Ende |
| 2 | `backFromCarsAndTestDriveRootsReturnsToPeopleWithoutClearingLists` | Zielwahl und echtes System Back, anschließend jeweils Zeile, FAB und Leiste |
| 3 | `validationSnackbarRemainsAboveKeyboardOnPersonForm` | Ungültige Eingabe, Scroll/Touch, nach der Meldung tatsächlichen IME-Inset und Snackbar-Geometrie prüfen |
| 4 | `predictiveBackCanBeCancelledAndCompletedInAllSections` | Gesten-Inset als Voraussetzung, echte Edge-Events, Abbruch/Abschluss, Android-/Compose-Idle |
| 5 | `listSwitchesRetainSections_andCancelledDraftsDoNotLeakIntoNewVisits` | Entwürfe eingeben, IME schließen und Cancel. Neubesuche mit leeren Entwürfen und null Writes prüfen |
| 6 | `bottomNavigationIsOnlyOnLists_andCancelReturnsToTheOriginList` | Listengeometrie, Editor ohne Bottom Bar, Cancel zum Ursprungs-Tab |
| 7 | `allDetailsSupportLoadingFailureAndRetryBelowTheirToolbar` | Fake-Ladegate, Progress-/Fehlerposition, kontrollierter Retry und Wiedererscheinen des Formulars |
| 8 | `swipesAskForConfirmationAboveFabAndBottomBar_withoutDeletingEarly` | Touch-Swipe, Bestätigungs-Snackbar samt Geometrie, Löschzähler vor und nach Confirm |
| 9 | `savingKeepsToolbarsVisible_withoutBottomBar_andBlocksBackInAllDetails` | Fake-Save-Gate und `saveStarted`, deaktivierte Aktion, Progress und blockiertes Back, dann expliziter Erfolg |
| 10 | `carDeleteConfirmationFormatsFullNameInEnglishAndGerman` | Lokalisierte Context-Kopien prüfen die Formatierung ohne globalen Locale-Wechsel |
| 11 | `personAndCarPickerResultsStillReachTheirViewModels` | Kontrollierte Datei-/URI-Ergebnisse, auf StateFlow warten, eigener Store und Dateibereinigung im `finally` |
| 12 | `queuedMessagesAndDeleteActionSurviveDestinationAndSectionChanges` | Eingespeiste Effects, einziger Host, Dismiss/Queue, gebundene Lösch-ID über Tabwechsel |
| 13 | `oldPersonVisitCannotCloseReopenedVisit_duringOverlappingTransitions` | Virtuelle Frames, zwei Visit-Delegates, alter Closing-Effect, höchstens ein Host |
| 14 | `lateCarClosingFromPeopleCannotPopTheSameCarInCarsHistory` | Verkäufer-Sheet ohne vorherige Texteingabe öffnen, dann alter Car-Effect bei überlappender Navigation und fremdem Owner |
| 15 | `personToCarAndBackKeepsThePersonDraftInItsOriginalHistory` | Draft mit Fokus ändern, Verkäufer-Button scrollen/tippen, Sheet-Zeile, Car-Form, Back, unveränderter Personen-Draft und null Writes |
| 16 | `systemBackCancelsCreateFormsInAllSections` | Create und System Back in drei Bereichen, Geometrie und null Writes |

Pro Methode entstehen eine neue Testinstanz, frische `LayoutData`-Flows und Delegates sowie ein neuer Activity-/Composition-Lifecycle. Im Klassenlauf haben die Methoden denselben Instrumentation-Prozess. `MainApplication` startet globales Koin und öffnet Room im Hintergrund. Das Harness überschreibt vor `setContent` sechs Daten-Ports, Effect-Factories und `AppTiming`. Die Tests schreiben in die pro Test erzeugten Fakes. Die Instanzen der Listen-ViewModels leben im Testhost, die Detail-ViewModels in den jeweiligen dekorierten Entries. `findGate` und `saveGate` werden nur in den zugehörigen Prüfungen gesetzt. Die Verkäufer-Fixture liefert für `person` ein Angebot `car` mit Anzeige „Test Car“. Save hat in diesen Läufen keine gesetzte Save-Sperre im Fake. [Fixture und Setup](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt#L103) · [Daten-Ports](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt#L640) · [MainApplication](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/MainApplication.kt#L22) · [Koin-Verdrahtung](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/di/appModules.kt#L171)

Ein Isolationsrisiko bleibt im Quellcode sichtbar. `@After` entlädt globale Koin-Overrides, während die äußere Compose-Rule den Host erst anschließend schließt. Der vorhandene Koin-4.2.2-Quellcode von `InstanceRegistry.unloadModule` entfernt die Mappings, ohne die vorher überschriebenen Definitionen wieder einzusetzen. Die nächste Methode lädt neue Overrides. Der Save-Fehler ist bereits isoliert und als erste Methode der Klasse aufgetreten. Ein vorausgehender Test derselben Klasse ist dafür keine notwendige Bedingung. Die Positionswahl in `class-03` bestätigt außerdem, dass der Fehler nach einem erfolgreichen Save innerhalb derselben Methode auftreten kann. Der jeweils vorausgehende `lateCarClosing…`-Test und der Person→Car-Pfad waren in allen drei Klassenläufen erfolgreich. Ein Übertrag von Fixture-, Activity- oder Koin-Zustand wurde bei keinem Fehler festgestellt.

`awaitText` prüft Semantics-Existenz im unmerged Tree. Das anschließende Compose-Idle garantiert weder das Ende einer Android-IME-Animation noch eine vollständig sichtbare Trefferfläche. Die lokal geprüften Compose-UI-Testquellen 1.13.0 zeigen, dass `waitUntil` Wall Time verwendet und bei `autoAdvance` Compose-Frames fortschaltet. `performTextReplacement` fokussiert das Feld und setzt Text per Semantics. `performScrollTo` arbeitet mit dem aktuellen Scroll-Viewport. Androids `performClick` injiziert danach einen Touch-Tap. `assertIsDisplayed` verlangt eine nicht leere sichtbare Überschneidung, garantiert aber keine vollständige Sichtbarkeit oder einen freiliegenden Mittelpunkt. Die explizite IME-Prüfung existiert im Validierungstest nach dem Klick, im betroffenen Save-Test gibt es vor dem Scrollen keine solche Zustandsprüfung. [Testhelfer](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt#L561) · [Save- und Validierungstests](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt#L421)

## 4. Produktiver Save-, Snackbar- und Navigationspfad

Person, Car und TDrive verwenden lokale Scaffolds mit `imePadding()`. Ihr Formular verwendet `innerPadding`, Insets-Consumption und vertikales Scrollen. Toolbar und Formular haben verschiedene Save-Nodes. Der Test selektiert über sichtbaren Text plus OnClick den Formularbutton. Die Toolbar-Aktion verwendet eine Content Description. Auf der Liste liegen FAB und Bottom Navigation im jeweiligen Scaffold. Der Test prüft die Snackbar später über beiden Layout-Elementen. [PersonAdapter](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt#L121) · [PersonScreen](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonScreen.kt#L137) · [CarAdapter](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/comp/CarAdapter.kt#L114) · [TDriveAdapter](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/tdrives/input_detail/comp/TDriveAdapter.kt#L82)

Die Formularaktion sendet den Save-Intent. Die ViewModels prüfen Laden, Saving, Closing und bei Person/Car Bildarbeit. Sie validieren den normalisierten Entwurf und setzen `isSaving` vor dem suspendierenden Schreibvorgang. Person und Car aktualisieren über UseCases, die die Bildsession nach erfolgreicher Persistenz abschließen. TDrive schreibt direkt über seinen Repository-Port. Nach dem erfolgreichen Result folgen `ShowMessage` und `NavigateBack(Save)`; Fehler nehmen den `ShowError`-Pfad. Mögliche Save-Stufen sind daher Klick, akzeptierter Intent, Validierung, Repository-Aufruf, Bildabschluss, Effects und Pop. Der betroffene Test beobachtet nach dem Klick zuerst den Nachrichtentext und erreicht den gemeinsamen Schreibzähler nur am Ende. [PersonViewModel](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L243) · [CarViewModel](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/cars/input_detail/CarViewModel.kt#L276) · [TDriveViewModel](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/tdrives/input_detail/TDriveViewModel.kt#L255) · [PersonUcUpdate](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcUpdate.kt#L13) · [CarUcUpdate](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/domain/usecases/CarUcUpdate.kt#L14)

`EffectDelegate` liefert die Effects über einen gepufferten Channel. `EffectHandler` sammelt und protokolliert jeden empfangenen Effect. `AppNavigation` hält einen gemeinsamen `SnackbarHostState` und einen Controller-Scope oberhalb der Entries. Der Controller startet die kurze Meldung über `showSnackbar`. Die Adapter zeigen ihren Host nur am aktiven Entry. Der Navigator setzt beim akzeptierten Pop `SAVE`, das Display nutzt ihn für die Animation. Zusammen mit erfolgreichen Referenzläufen liefert der erwartete Effect- und Pop-Ablauf einen positiven Vergleich zum Timeout. [EffectDelegate](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectDelegate.kt#L12) · [EffectHandler](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/EffectHandler.kt#L12) · [SnackbarController](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/effects/SnackbarController.kt#L15) · [AppNavigation](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt#L42)

Beim Person→Car-Pfad sendet „Angebotene Fahrzeuge“ zunächst `CarsRequested`. `PersonViewModel.loadCars` prüft ID und Busy-/Closing-Zustände, liest `findBySellerId`, veröffentlicht `cars` und emittiert `ShowCars`. Der PersonAdapter öffnet darauf das `ModalBottomSheet`. Erst die Auswahl der Zeile „Test Car“ erzeugt über den gebundenen Callback einen `CarKey(carId, entryId)` im People-Stack. `CarViewModel` lädt erst danach per `findById`. Der Pop kehrt zum gleichen `PersonKey` und seinem Entry-Store zurück. Der Entwurf bleibt in dessen ViewModel. Der historische Timeout an Zeile 279 lag **vor** der Auswahl der Fahrzeugzeile. Ein Guard beim Car-Push, eine Car-Transition und ein Car-Detail-Read liegen hinter dieser fehlgeschlagenen Assertion. Offen sind der Touch auf den Verkäufer-Button, die Annahme von `CarsRequested`, das Laden der Angebote, der `ShowCars`-Effect sowie Anzeige und Abfrage des Sheet-Inhalts. [Test](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/AppNavigationLayoutTest.kt#L274) · [PersonViewModel](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/PersonViewModel.kt#L136) · [PersonAdapter](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonAdapter.kt#L84) · [Bottom Sheet](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/people/create_detail/comp/PersonScreen.kt#L183) · [EntryProvider](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt#L91)

`MultiNavigationState` hält drei getrennte Stacks. `isActive(owner, key)` prüft den ausgewählten Owner und den vollständigen obersten Visit-Key. `MultiNavigator` wendet diese Prüfung auch auf verspätete Callbacks an. `NavigationEntries` erhält Saveable-State- und ViewModelStore-Decorators pro Owner. `MultiNavDisplay` verbindet sie mit NavDisplay und `NavigationAnimations`. `RememberNavKey` betrifft die restaurierbare Auswahl. In den Fehlerläufen wurde keine Restoration ausgelöst. `BackStackOperations` loggt angenommene Mutationen; ein fehlendes Log allein weist keine bestimmte Guard-Entscheidung nach. Der Diff zu `b04994fe` zeigt unveränderte Layout-Testdatei und Detail-Screens/-Adapter, bei geänderter Navigationsintegration. Der Vergleich belegt keine historische Fehlerfreiheit. [NavigationKeys](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/NavigationKeys.kt) · [Shared Multiple](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple) · [NavigationAnimations](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt) · [BackStackOperations](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt)

## 5. Fehlerdaten und Ursachenbewertung

### Unsichtbarer Save-Button

`save-02` und `class-02` scheiterten bei Person. `class-03` scheiterte bei Car nach dem geloggten Person-Pop und Wechsel in den Cars-Stack. Die Logs zeigen in allen drei Fällen einen akzeptierten Detail-Push und `onShown` vor der vom Runner gemeldeten Assertion. Die tatsächliche Reihenfolge von Scrollanforderung, Insets und Assert innerhalb dieses Zeitfensters ist unbekannt. Die XML-Reports enthalten denselben Stacktrace:

```text
java.lang.AssertionError: Assert failed: The component with
(Text + InputText + EditableText contains 'Speichern' (ignoreCase: false))
&& (OnClick is defined) is not displayed!
  at androidx.compose.ui.test.AssertionsKt.assertIsDisplayed(Assertions.kt:35)
  at de.rogallab.mobile.ui.navigation.AppNavigationLayoutTest.clickSave(AppNavigationLayoutTest.kt:578)
  at de.rogallab.mobile.ui.navigation.AppNavigationLayoutTest.allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar(AppNavigationLayoutTest.kt:427)
```

**Nachgewiesen:** Der Matcher erreichte die Sichtbarkeitsprüfung nach `performScrollTo`. Die Assertion brach vor `performClick` ab. Der betreffende Schreibvorgang, Bild-Commit, Effect-Transport und Save-Pop können diesen Abbruch nicht verursacht haben. Eine Toolbar-Verwechslung passt wegen der Content Description nicht zum gefundenen Text-Matcher.

**Stark begründet:** Scrollen gegen einen noch wechselnden Viewport oder ein nachfolgendes Fokus-Relayout kann den Button nach dem Scrollschritt wieder außerhalb des sichtbaren Bereichs lassen. Das Harness prüft den fertigen IME-Zustand vor diesem Schritt nicht. Es fehlen Koordinaten und Scrollposition vor/nach der Assertion dieser drei Läufe. Ein echter Layoutfehler unter stabiler IME bleibt deshalb offen.

### Fehlende Erfolgsmeldung

`save-05` scheiterte nach dem Klickpfad bei Person. `ShowMessage`, `ShowError` und ein Pop fehlen in dem Zeitfenster im Log des Testprozesses. Erfolgreiche Kontrollen zeigen die protokollierten Save-Effects und Pops. Der aktive geloggte Stack war `[PeopleKey → PersonKey(personId=person, entryId=9a8e04a2-3fcb-4233-b501-48a532285dc9)]`. Die anderen Owner starteten an ihrer Wurzel.

```text
java.lang.AssertionError: Expected UI text: Test Person wurde gespeichert.
  at de.rogallab.mobile.ui.navigation.AppNavigationLayoutTest.awaitText(AppNavigationLayoutTest.kt:619)
  at de.rogallab.mobile.ui.navigation.AppNavigationLayoutTest.allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar(AppNavigationLayoutTest.kt:433)
Caused by: androidx.compose.ui.test.ComposeTimeoutException:
Condition still not satisfied after 15000 ms
  at androidx.compose.ui.test.AndroidComposeUiTestEnvironment$AndroidComposeUiTestImpl.waitUntil(ComposeUiTest.android.kt:1017)
  at androidx.compose.ui.test.junit4.AndroidComposeTestRule.waitUntil(AndroidComposeTestRule.android.kt:506)
  at de.rogallab.mobile.ui.navigation.AppNavigationLayoutTest.awaitText(AppNavigationLayoutTest.kt:614)
```

Der vorhandene `awaitText`-Dump wurde am Timeout um 14:28:12.982 vor dem Teardown geschrieben. Die IME war seit dem geloggten `onShown` um 14:27:58.114 eingeblendet. Der Dump zeigt „Person bearbeiten“, den fokussierten Vornamen „Test“ und das interaktive Formular. Viewport und leerer SnackbarHost enden bei **y=1541 px**. Scrollwert war 0 bei Maximum 436. Der aktiv wirkende „Speichern“-Node lag mit **y=1690–1803 px** vollständig darunter. Die bloßen Node-Koordinaten belegen gerade keine Sichtbarkeit. Der Focus, das Formular und der leere Host belegen den Zustand am **Timeout**. Die Daten erfassen weder die Touch-Koordinate noch den Viewport am **Klick**.

**Stark begründet:** Der Tap hat die Save-Aktion nicht erreicht oder wurde beim wechselnden Layout fehlgeleitet. Ein reiner Verlust einer bereits erfolgreich ausgespielten Snackbar erklärt weder den fehlenden geloggten Erfolgseffect noch den ausbleibenden Pop. **Offen:** Save-Intent am ViewModel, Guard-Entscheidung, tatsächlicher Repository-Aufruf und Bild-Commit wurden in diesem Test nicht separat beobachtet. Ein früher kurzzeitiger Zustand oder eine Ablehnung lässt sich aus dem späteren Dump allein nicht ausschließen. Ein Defekt des Snackbar-Hosts, der Navigation oder der UseCases ist anhand dieser Daten nicht nachgewiesen.

### Historischer Person→Car-Timeout

Der gemeldete Stacktrace enthält `AssertionError: Expected UI text: Test Car` bei `awaitText:619`, verursacht durch `ComposeTimeoutException` nach 15.000 ms bei `awaitText:614`, aufgerufen von der Testmethode an Zeile 279. In AP 8a.1 wurde er nicht reproduziert. Alle acht Pfadprüfungen zeigen korrekten Car-Push und Pop im People-Stack, erhaltenen Personen-Entwurf und unveränderte Origins. Deshalb gibt es für den historischen Fehler keinen aktuellen Fehler-Dump.

Der Verkäufer-Button liegt im selben Scroll-Formular, unterhalb der Save-Zeile. Der Test hat unmittelbar zuvor ein Feld fokussiert. Ein verfehlter Touch während des IME-Relayouts ist plausibel. Das erfolgreiche Laden und Rendern in den Kontrollläufen spricht gegen eine deterministisch falsche Verkäufer-ID oder Fixture. Ob historisch der Button nicht getroffen, der Request abgewiesen, `ShowCars` nicht zugestellt oder die Sheet-Zeile nicht gefunden wurde, bleibt offen. Ein gemeinsamer Mechanismus mit den Save-Fehlern ist möglich und über alle drei Fehlertypen hinweg unbewiesen.

### Grenzen der Geräteerfassung

Der externe Recorder reagierte auf das `failed:`-Ereignis. Die dabei angefertigten Screenshots und Window-/IME-Dumps zeigen bereits Launcher beziehungsweise Abbau der Test-Activity. Sie dokumentieren den Teardown und eignen sich nicht als Aufnahme des Fehlermoments. Aktuelle interne UiState-Werte, Hit-Test-Ergebnis und ein Screenshot unmittelbar vor dem Abbruch waren ohne Änderung der Tests nicht zugänglich. Der Timeout-Semantics-Baum und zeitgleiche Logs bleiben dafür die belastbaren Belege. Weitere Wiederholungen mit unverändertem Harness würden die fehlenden Messpunkte nicht gezielt erfassen.

## 6. Vorschläge für AP 8a.2 und Merge-Risiko

| Priorität | Kleine Änderung oder gezielte Diagnose | Risiken und Nachweis |
|---|---|---|
| 1 – Save-Synchronisation | Im IME-Save-Test auf den konkreten Fokus und das wirksame, abgeschlossene IME-Inset im gleichen Host warten. Erst im belegten verkleinerten Viewport den eindeutig bezeichneten, aktivierten **Formularbutton** scrollen. Vor dem echten einzelnen Tap seine Trefferfläche gegen den sichtbaren Viewport einschließlich IME prüfen. | Die Sichtbarkeitsanforderung für Person, Car und TDrive bleibt bestehen. Ein Ersatz durch Toolbar, Semantics-OnClick oder Schließen der IME würde das Prüfziel verändern. Bei stabilem Inset und fehlender Erreichbarkeit auf dem Gerät den betreffenden Screen als möglichen UI-Defekt weiter untersuchen. |
| 2 – Save-Pipeline beobachtbar machen | In `LayoutData` pro Entität Save-Beginn und erfolgreichen Write separat erfassen. Das vorhandene Gate aus dem Busy-Test kann Annahme, laufenden Save und Freigabe trennen. Danach den erwarteten Pop beziehungsweise aktiven Listen-Host, Text und Geometrie prüfen. Bei Fehler vor dem Abbau IME, Form-/Button-Bounds, Scrollwert, sichtbaren Host sowie Zähler und Semantics sichern. | Die kurze Snackbar direkt beim Wechsel berücksichtigen, damit die Diagnose sie nicht erst nach ihrem normalen Timeout sucht. Falls angenommenes Save und erfolgreicher Write ohne Effect auftreten, gezielt Bild-Commit, Cancellation und Effect-Zustellung unterscheiden. Die Produktivkorrektur dann an der zuerst nachgewiesenen defekten Stufe vornehmen. |
| 3 – Verkäufer-Sheet und Pfad trennen | In `personToCarAndBack…` die IME vor dem Verkäufer-Tap explizit in einen definierten Zustand bringen. Da der Pfadtest Entwurf und Owner prüft, kann er das Schließen samt abgeschlossenem Inset abwarten. Die Bedienbarkeit des Verkäufer-Buttons bei sichtbarer IME gegebenenfalls separat prüfen. Verkäufer-Fake-Aufruf und sichtbaren, anklickbaren Sheet-Eintrag als eigene Stufen beobachten, danach Car-Toolbar, geladenes Formular und Rückkehr. | Ein Misserfolg lässt sich dann als Touch-, Lade-, Sheet- oder Navigationsfehler einordnen. Beibehalten, dass der Car-Visit im People-Stack liegt, der ursprüngliche Personenentwurf bleibt und null Writes stattfinden. Die erwartete Fahrzeugzeile bleibt Bestandteil des Tests. |
| 4 – Isolationsdiagnose bei neuem Befund | Fixture-Identitäten sowie Reihenfolge von Composition-Abbau und Koin-Unload erfassen, falls weitere Fehler erst nach einer bestimmten Methode auftreten. Bei nachgewiesenem Übertrag den Testhost vor dem Entladen der Overrides sicher schließen und die DI-Isolation gezielt prüfen. | Der Save-Fehler als erste Methode und isoliert trägt keine allgemeine DI-Umstellung. Runner und Emulator-Einstellungen für Vergleichsläufe konstant halten. |

Für den Nachweis der Behebung in AP 8a.2 dieselbe Matrix erneut ausführen und die zustandsbasierten Zwischenprüfungen auswerten. Erwartet sind genau ein erfolgreicher Save je Entität, reguläre Rücknavigation, sichtbare Snackbar oberhalb von FAB und Bottom Bar sowie der Car-Roundtrip mit unverändertem Entwurf und null Writes. AP 8a.3 prüft anschließend Build, Unit-Tests und Android-Suiten projektübergreifend. Vier aktuelle Fehler reichen aus, die Freigabe auf diese Nachweise zu verschieben. Die Analyse liefert keinen Anlass für eine Änderung der Shared-Architektur oder neue allgemeine AGENTS.md-Regeln.

## 7. Git-Abschluss

`git status`, `git diff --stat`, `git diff --check`, `git diff --name-only` und `git log -3 --oneline` ausgeführt. `git diff --exit-code b19d27aa --` bestätigt den identischen versionierten Bestand. Neu sind ausschließlich dieser Bericht und das kompakte Nachweisarchiv. AP 8a.1 endet auf `develop/navigation3` bei `b19d27aa`.
