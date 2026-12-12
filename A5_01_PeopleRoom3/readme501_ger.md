# A5_01_PeopleRoom3

## Zielsetzung und Voraussetzungen

Dieses Lehrprojekt persistiert Personen lokal mit Room 3. Liste und Editor zeigen unidirektionalen Datenfluss, getrennte Anzeige- und Formularmodelle, Bildbearbeitung und typisierte Effects. Die Persistenzimplementierung gehört zum Modul; Shared liefert Bildspeicher, Bildsession-Koordination, Effect-Transport und Hilfen für die Präsentation.

Vorausgesetzt werden Kotlin-Data-Classes und Nullability, SQL-Grundlagen, Coroutines und Flow, State Hoisting in Compose sowie Constructor Injection mit Koin.

## Lernziele

Studierende können:

- Room-Entity und DAO definieren und den über KSP erzeugten Datenbankzugriff erklären.
- Editierbare Eingaben, Domain-Entitäten, persistente Zeilen und Anzeigeprojektionen unterscheiden.
- Eine Benutzeraktion über Intent, ViewModel, UiState und Compose verfolgen.
- Persistente Ladefehler von einmaligen Meldungs- und Navigationseffects unterscheiden.
- Normalisierung, Validierung und einen unveränderlichen Save-Snapshot erklären.
- Datenbankpersistenz mit einer separat verwalteten Bildsession koordinieren.
- Abhängigkeitslebensdauern und die gemeinsame Session eines Editors und seiner Use Cases nachvollziehen.

## Komponenten und Modellgrenzen

| Komponente | Verantwortung |
| --- | --- |
| `MainApplication` | Startet Koin und öffnet Room asynchron |
| `di/appModules.kt` | Verbindet Datenbank, DAO, Ports, Use Cases und ViewModels |
| `PersonForm` | Hält editierbare Rohtexte und die aktuelle Bildauswahl |
| `PersonValidator` | Liefert null bei gültiger Eingabe oder einen lokalisierten Fehlertext |
| `Person` | Domain-Entität für Repository-Operationen und Use Cases |
| `PersonDto` | Room-annotierte Darstellung einer Tabellenzeile |
| `PersonListItem` | Anzeigewerte für die Liste |
| `PersonRepository` | Mappt Domain/DTO, schreibt und lädt einzelne Personen |
| `PersonReadModel` | Projiziert beobachtete Zeilen direkt auf Listenelemente |
| `PersonViewModel` | Koordiniert Formular, Save/Cancel und Bildaktionen |
| `PeopleViewModel` | Beobachtet Listenelemente, wiederholt Laden und fordert bestätigtes Löschen an |
| Adapter und Screens | Verbinden Feature-Zustand und Aktionen mit Darstellung und Host-Callbacks |
| `AppNavigation` | Verbindet Navigationszustand, Operationen, ViewModels und gemeinsamen Snackbar-Zustand/Controller |

Die Modelle bilden explizite Grenzen und sind nicht beliebig austauschbar. `PersonInputMapping.kt` mappt Form und Domain; `data/mapping/mappings.kt` mappt DTO, Domain und Projektion. Mapping allein stellt keine Gültigkeit her.

## Room-Schema und Operationsverträge

`PersonDto` definiert `@Entity(tableName = "Person")`:

| Spalte | Kotlin-Typ | Bedeutung |
| --- | --- | --- |
| `id` | `String` | Identität über Primary Key |
| `firstName`, `lastName` | `String` | Erforderliche Namenswerte |
| `email`, `phone` | `String?` | Optionale Kontaktwerte |
| `imagePath` | `String?` | Referenz auf eine separat gespeicherte App-Bilddatei |

`AppDatabase` registriert diese Entity und stellt `IPersonDao` bereit. Koin konfiguriert `people51.db`, Schemaversion 1, `BundledSQLiteDriver`, Query-Coroutine-Kontext und Erstellungs-Callback. Room erzeugt Datenbank- und DAO-Implementierungen über KSP.

Das DAO sortiert Beobachtungen nach Nachname und Vorname. Inserts verwenden `OnConflictStrategy.ABORT`; Update und Delete liefern die Anzahl betroffener Zeilen. Das Repository prüft Schreibergebnisse und überführt Operationsfehler mit `resultOf()` in `Result.failure`. Cancellation wird weitergeworfen.

`Result.success(null)` bei `findById()` bedeutet, dass die Zeile fehlt, und unterscheidet sich von einem fehlgeschlagenen Zugriff. Reaktive Listenbeobachtung gehört zu `IPersonReadModel`, nicht zum schreibenden Repository-Port.

## Eingabe, Save und Beobachtung

**Eingabe:** TextField-Callback → Adapter → Änderungs-Intent → ViewModel → aktualisierte Form im UiState → Darstellung.

Eingabe-Handler erhalten Rohwerte einschließlich führender und nachgestellter Leerzeichen sowie des Doppelnamen-Zwischenstands `"Anna "`. Feldvalidierung liefert Hinweise, ohne diese Werte umzuschreiben.

**Save:** Form normalisieren → normalisierte Form im UiState übernehmen → validieren → Domain-Snapshot bilden → Create-/Update-Use-Case → Repository → DTO-Mapping → DAO → Room → Bildsession-Commit.

Nur eine gültige Form wird zur Persistierung gemappt. Leere optionale Kontaktfelder werden null; die Normalisierung entfernt äußere Namensleerzeichen und erhält innere. Die Schreiboperation verwendet ihren erfassten Snapshot statt den Editorzustand erneut zu lesen.

**Beobachten:** Room-Invalidierung → DAO-Flow → ReadModel-Projektion → `Flow<Result<List<PersonListItem>>>` → `PeopleViewModel` → UiState → Adapter → Liste.

Das ReadModel besitzt keinen separaten Bestand. `map` projiziert Zeilen, `flowOn` wählt den Dispatcher der vorgelagerten Verarbeitung, und `catch` liefert ein Fehlerergebnis unter Wahrung von Cancellation. Stabile Listen-IDs erhalten die Zeilenidentität bei einer durch Namensänderung beeinflussten Sortierung.

## Ladeergebnisse und Retry

Der Listenadapter stellt Laden, persistenten Fehler oder Listeninhalt dar. Retry setzt den Ladeguard synchron, wartet mit `cancelAndJoin()` auf den vorherigen Collector und beginnt eine neue Beobachtung. Ladefehler erzeugen keine zusätzliche Fehler-Snackbar.

Der Editor unterscheidet `NotFound` und `Failed`. Bei fehlender Person wird Verlassen angeboten; bei technischem Ladefehler das erneute Laden derselben ID. Create startet mit leerem Formular ohne Einzelabfrage einer Person.

`collectAsStateWithLifecycle()` steuert die State-Collection des Adapters und beendet nicht automatisch jede ViewModel-Arbeit. `EffectHandler` sammelt separat über `LaunchedEffect`, solange er komponiert ist. Coroutine-Cancellation ist Kontrollfluss und kein Benutzerfehler.

## Bilder und Abhängigkeitslebensdauern

Bilddateien liegen im App-Speicher; Room speichert ihre Pfade. Jeder Editor löst eine `IImageEdit`-Session auf. Delegate und beide parametrisierten Save-Use-Case-Factories erhalten über `parametersOf(imageEdit)` dieselbe Instanz. Unterschiedliche Editorinstanzen erhalten getrennte Sessions. Personen verwenden `REPLACE` mit maximal einem Bild.

Galerie- und Kamera-Handler liefern Ergebnisse an das ViewModel. `ImageEditDelegate` koordiniert Import, Übernahme und Auswahllimit; die Session unterscheidet originale und aktuell ausgewählte Pfade. Ungenutzte neue Bilder können bei Replace oder Remove sofort bereinigt werden. Persistierte Originale sind bis zum Commit nach erfolgreichem Save geschützt. Cancel verwirft neue Sessiondateien und erhält Originale.

Der Delete-Use-Case erhält eine ID, lädt die aktuelle Person nach, löscht ihre Zeile und versucht anschließend die Bildbereinigung. Gewöhnliche Cleanup-Fehler werden protokolliert; Cancellation wird weitergegeben. Room-Transaktionen und lokale Dateioperationen sind getrennte Ressourcen und keine gemeinsame atomare Operation.

Picker-Handler bleiben komponiert, wenn Lade- oder Fehlerdarstellungen das Formular ersetzen oder eine Save-Darstellung es überlagert. Kameravorbereitung und ViewModel-Bildarbeit bilden den gemeinsamen Bild-Busy-Zustand. UI-Sperren ergänzen die Save-, Bild- und Closing-Guards des ViewModels.

Koin-Singletons teilen Datenbank-/DAO-Dienste und Feature-Ports. Factories liefern Use Cases und qualifizierte EffectDelegates. Navigation-Entry-ViewModelStores begrenzen Editorzustände unabhängig von der Singleton-Infrastruktur. Der injizierte IO-Kontext dient Room; sein Dispatcher dient der ReadModel-Verarbeitung. `AppTiming` liefert in Tests überschreibbare Lehrwartezeiten.

## Effects, Löschbestätigung und Navigation

**Effect:** ViewModel → EffectDelegate → EffectHandler im Adapter → Host-Callback → Navigation oder Snackbar.

EffectDispatcher löst Strings über `IStringProvider` auf und protokolliert übergebene Ursachen. Er besitzt keinen persistenten Ladezustand. Suspendierende Methoden arbeiten in der aufrufenden Coroutine; nur launch-Präfix-Methoden starten eine neue. Save sendet Bestätigung und Navigationsanforderung sequenziell; Versand bestätigt noch keine abgeschlossene UI-Verarbeitung.

**Bestätigtes Löschen:** Swipe → RequestRemove → ConfirmRemove-Effect → Adapter → Action-Snackbar des Hosts → Action-Callback → ConfirmRemove-Intent → Delete-Use-Case. Ablauf oder Dismiss lässt die Zeile unverändert. Die Liste ändert sich über die folgende Room-Beobachtung statt durch vorzeitiges Entfernen.

Fehler-Snackbars sind zeitlich begrenzt und früher schließbar; sie verlangen keine Bestätigung. AppNavigation merkt sich einen gemeinsamen SnackbarHostState und einen SnackbarController oberhalb von NavDisplay. Dessen CoroutineScope überlebt Navigationswechsel. Die aktuelle Meldung und wartende showSnackbar-Aufrufe bleiben deshalb erhalten.

Jeder Adapter besitzt das Scaffold seines Screens: TopAppBar, SnackbarHost und bei People den FAB-Slot. Der EntryProvider in AppNavigation reicht den gemeinsamen Zustand weiter und fragt NavigationState.isActive erst im komponierten Entry-Inhalt ab. Die Methode vergleicht den vollständigen Key-Wert einschließlich personId und serialisierter entryId mit dem aktuellen Backstack-Ende. Dieser Zugriff auf Navigation 3s SnapshotStateList bleibt reaktiv; es wird kein Boolean beim Erzeugen des Providers eingefroren. Verschiedene PersonKey-Werte werden unterschieden; wiederhergestellte wertgleiche Keys bezeichnen weiterhin denselben Navigation-3-Content. Nur der aktive Eintrag komponiert einen SnackbarHost, auch wenn während einer Animation mehrere Adapter leben. Predictive Back behält den bisherigen Host bis zum tatsächlichen Pop; ein Gestenabbruch ändert den Besitzer nicht.

Material 3s SnackbarHost startet seinen Timeout beim Eintritt in die Composition in einem LaunchedEffect. Beim Wechsel zu einem anderen Host beginnt die volle Anzeigedauer einer bereits aktiven Meldung erneut. Wiederholte Navigation kann sie daher verlängern. Das wird für dieses Beispiel akzeptiert. Meldung, Action-Continuation und Queue bleiben im SnackbarHostState; eine eigene Restzeitberechnung, globale Screen-Layoutverwaltung oder Nachrichtenqueue ist nicht erforderlich.

Das Scaffold kennt die Komponenten, die es tatsächlich anordnet. PeopleAdapter überlässt den Abstand zwischen FAB und Snackbar dem Scaffold. PersonAdapter verwendet imePadding am gesamten Scaffold, damit Snackbar und scrollbares Formular oberhalb der Tastatur bleiben. Beide Adapter wenden innerPadding einmal an und konsumieren es; TopAppBar nutzt ihre standardmäßigen System-Inset-Abstände. AppNavigation enthält weder Scaffold noch FAB-Größen, IME-Arithmetik oder manuelle Snackbar-Abstände. Ein Scaffold ist ein Layout-Container und keine Architekturgrenze.

```text
AppNavigation: NavigationState + Navigator + gemeinsamer Snackbar-State/Controller
└─ AppNavDisplay → NavDisplay + Entry-Decorators
   ├─ PeopleAdapter: Scaffold → TopAppBar, aktiver SnackbarHost, FAB, Content
   └─ PersonAdapter: Scaffold + IME → TopAppBar, aktiver SnackbarHost, Content/Overlay
```

System-Back im Editor fordert Cancel an und respektiert dessen Guards. Der Toolbar-Pfeil fordert bei verfügbarem Formular Save an, bei Ladefehler Cancel. `NavDisplay.onBack` ist ein Backstack-Fallback und führt selbst keinen Bildsession-Discard aus. Save-/Cancel-Effects bestimmen die Pop-Animation. Serialisierbare NavKeys beschreiben Ziele; Decorators ordnen sicherbaren Zustand und ViewModels den Einträgen zu.

## Initialisierung und Fehlergrenzen

`SeedDatabase.onCreate(connection)` läuft bei erstmaliger Datenbankerstellung, nicht bei jedem Öffnen oder einer vorhandenen leeren Tabelle. Es verwendet Rooms bereitgestellte Verbindung, gebundene SQL-Parameter und explizite SQL-NULL-Werte statt eines rekursiv öffnenden DAO-Zugriffs. Schema, Seed-Zeilen und Datenbankversion gehören zur Erzeugungstransaktion. Bilddateiseiteneffekte gehören nicht zu dieser SQL-Transaktion.

`MainApplication` öffnet eine Reader-Verbindung in einem anwendungsweiten IO-Scope, um die Erstellung anzustoßen. `resultOf()` liefert Operationsfehler und reicht Cancellation weiter; das `onFailure` der Anwendung protokolliert. Ein späterer DAO-Zugriff kann erneut versuchen, die Datenbank zu öffnen.

## Tests und Lernpfad

Vorhandene Tests behandeln Form-Mapping, Repository-/DAO-Ergebnisverträge, ReadModel-Projektion, Use Cases, Bildsessions, Koordination, Retry, Cancellation, Navigation und Ressourcen. Seed-Tests unterscheiden Ersterstellung vom Wiederöffnen einer absichtlich geleerten Datenbank. Unit-Tests mit Fake-DAO sind von Tests echter Room-Abfragen zu unterscheiden; Galerie-/Navigations-Instrumentierung prüft Android-Integration.

1. Die vier Modelle lesen und Erzeuger sowie Verbraucher zuordnen.
2. Eine Namensänderung vom TextField bis zum UiState einschließlich `"Anna "` verfolgen.
3. Save über Normalisierung, Validierung, Mapping und Persistierung nachvollziehen.
4. Die neue Listensortierung nach erfolgreichem Update beobachten.
5. Eine gemeinsame Editor-Bildsession durch Commit und Discard verfolgen.
6. Swipe-Bestätigung über die Snackbar-Action bis vor die Löschung verfolgen.
7. Retry, Cancellation und die unterschiedlichen Lebensdauern von Activity, ViewModel, Collection und Anwendungsarbeit erklären.
8. Am Erstellungs-Callback begründen, warum eine geleerte Datenbank beim Wiederöffnen leer bleibt.

Historischer Quellcodeverweis, keine Spezifikation der aktuellen Implementierung: [MobileSystems, Revision 6e82a97](https://github.com/berndRog/MobileSystems/tree/6e82a973e40dfe863076ac227a70fca73396e8b4/A5_01_PeopleRoom3).

## Einheitlicher Ein-Backstack-Standard

A5_01 ist die Ein-Backstack-Referenz für dieselben Architekturprinzipien wie A5_11 und A5_02. Navigationszustand, Operationen, App-Verdrahtung und Darstellung sind getrennt:

```text
ui/navigation/
├── NavigationState.kt
├── Navigator.kt
├── NavigationKeys.kt
├── BackStackOperations.kt
└── comp/
    ├── AppNavigation.kt
    └── AppNavDisplay.kt
```

| Komponente | Verantwortung |
| --- | --- |
| NavigationState | Ein gespeicherter Backstack, flüchtiger PopReason und reaktive lesende Abfragen |
| Navigator | Entry-Guards, Push/Pop, System Back und Stack-Logging |
| AppNavigation | ViewModels, EntryProvider, Adapter-Callbacks und gemeinsamer Snackbar-Zustand/Controller |
| AppNavDisplay | Direkte Stack-Darstellung, dauerhafte Decorators, Transitionen und Back-Callback |

NavigationAnimations und PopReason werden über Shared mit den Mehr-Backstack-Projekten gemeinsam verwendet. BackStackOperations bleibt bis zur Navigator-Migration als identischer lokaler internal-Helfer erhalten. Eine separate AppNavEntryProvider-Datei entfällt: AppNavigation enthält die app-spezifische Key-Adapter-Zuordnung. Sie erzeugt NavigationState und Navigator intern mit remember und bietet keine öffentlichen Testzustandsparameter.

rememberNavigationState verwendet rememberNavBackStack(PeopleKey). Die öffentliche Stack-Ansicht bleibt stabil, unveränderbar und reaktiv; veränderbare Daten und PopReason-Setter bleiben modul-intern. Aktivitätsprüfungen lesen keine Listenkopie. PersonKey behält fachliche personId und serialisierte entryId, die bei jedem Navigationswunsch neu entsteht. Ein neuer Besuch derselben Person erhält eine neue Entry-Identität; restaurierte wertgleiche Keys bezeichnen den ursprünglichen Besuch.

Navigator prüft das aktuelle Stack-Ende beim Callback-Aufruf. Verdeckte oder entfernte Entries und alte Besuchs-IDs dürfen weder pushen noch einen neueren Besuch schließen. Akzeptiertes Closing verwendet SAVE oder CANCEL; abgewiesene Operationen ändern weder Stack noch PopReason. System Back delegiert mit CANCEL an navigateBack. An der Wurzel liefert es false, ohne einen der Werte zu ändern. Dies unterscheidet sich bewusst vom Mehr-Stack-Navigator, der zusätzlich die Rückkehr zum Startbereich behandelt.

AppNavDisplay verwendet NavDisplay(backStack, entryDecorators, entryProvider). Navigation 3 führt intern rememberDecoratedNavEntries aus. Eine dauerhafte Kompositionsstelle erhält SaveableStateHolder- und ViewModelStore-Decorators; eine separate NavigationEntries-Extension bietet für einen Stack keinen zusätzlichen Nutzen. Ein ausdrücklicher onBack-Callback verhindert, dass NavDisplay die öffentliche lesende Ansicht verändert. An der alleinigen Wurzel kann sein interner Back-Handler deaktiviert sein und Android die normale Activity-Back-Verarbeitung übernehmen; auch false im Callback erlaubt das Beenden der Activity.

PeopleViewModel lebt oberhalb der Ziele. Jedes PersonViewModel entsteht innerhalb seines dekorierten Entries mit parametersOf(key.personId); Koin-Konfiguration und Bildsession je Editor bleiben erhalten. Verdeckte Entries behalten Stores und Zustand; gepoppte Entries geben diese nach Ende ihrer Darstellungslebensdauer frei. Ein neuer Besuch erhält ein neues Editor-ViewModel.

Das Feature besitzt weiterhin das Closing: Toolbar-Back fordert bei benutzbarem Formular Save an, bei Ladefehler Cancel. Editor-System-Back fordert über den bestehenden NavigationBackHandler Cancel einschließlich Bildsession-Discard und Busy-Guards an. Erfolgreiches Save sendet Meldung und Closing-Effect; fehlgeschlagenes Save oder Discard löst keinen Pop aus. Der Abbruch von Predictive Back löst kein abgeschlossenes Closing aus.

Beide Adapter-Scaffolds, FAB, IME-Verarbeitung, innerPadding, Overlays und Picker-Handler bleiben unverändert. Gemeinsamer Snackbar-Zustand und Controller-Scope überleben Zielwechsel. Nur der aktive Entry komponiert einen Host, auch während überlappender Transitionen. Beim Hostwechsel startet der Timeout neu, während Meldung, Queue und Action erhalten bleiben. Löschen bleibt eine Bestätigung vor dem Entfernen, kein Undo. Room, ReadModel-Verträge und Bildsession-Verarbeitung bleiben unverändert.

NavigationStateTest prüft Initialzustand, unveränderbare lebende Ansichten und restaurierte Besuchsgleichheit. NavigatorTest prüft akzeptierte und abgewiesene Operationen, alte/verdeckte Callbacks, SAVE/CANCEL, Root-System-Back und Logging. NavigationRestorationTest verwendet StateRestorationTester mit der produktiven Factory und prüft vollständigen Stack und Besuchsidentitäten; dies ist Saveable-State-Restore, kein vollständiger Process-Death-Test. AppNavDisplayTest verwendet echte Darstellung/Decorators und prüft verdeckte Entry-ViewModels, Scroll-/Saveable-State, Store-Freigabe und neue Besuche. AppNavigationTest behält seine Layout-, Queue-/Action-, Closing- und Gesten-Assertions; sein technischer Provider-Harness verwendet jetzt produktiven Zustand, Navigator und Display. Compose-Tests laufen mit vorhandenen Abhängigkeiten instrumentiert.

Der didaktische Weg beginnt mit Keys → NavigationState → Navigator → AppNavigation → AppNavDisplay, danach folgen Saveable State und Entry-Lebensdauer. Mehrere Backstacks ergänzen TopLevelKeys, gespeicherte Key-Auswahl, Owner-Prüfungen, unabhängig erhaltene Decorators, Entry-Zusammensetzung und BottomNavigation. A5_01 benötigt ausdrücklich weder Auswahlserializer noch TopLevelKey, Owner-Parameter, Stack-Map oder BottomNavigation. Das Ein-Stack-Modell kann später auf A5_10 übertragen werden, ohne Netzwerk- oder Serverbildlogik zu übernehmen.

Es gelten drei Leerzeichen, mehrzeilige Deklarationen ab zwei Parametern, Trailing Commas, hilfreiche Named Arguments, englische Erläuterungen und deutsche Didaktikblöcke. State, Navigator und Display bleiben in diesem Migrationsschritt lokal; gemeinsame Animationen und PopReason kommen aus Shared. Ein generisches Framework entsteht nicht.

## Gemeinsame Navigationskomponenten in Shared – AP 7b.1

NavigationAnimations und PopReason liegen ausschließlich unter Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter-, SAVE-, CANCEL- und Predictive-Transitionen sind unverändert; die Anwendung liefert weiterhin ihre bisherige Animationsdauer.

BackStackOperations liegt zusätzlich als internal-Helfer in Shared. Die unveränderte lokale Kopie und ihre Tests bleiben bis AP 7b.2 (Single) bzw. AP 7b.3 (Multiple), weil lokale Navigatoren keine internen Shared-Funktionen aufrufen dürfen. Die lokale Dateistruktur oben enthält deshalb zwei Dateien weniger. Die vollständige State-/Navigator-/Display-Auslagerung ist noch nicht erfolgt; AppTiming-Injection und konkrete Keys bleiben vorläufig lokal.

Fachliches Closing, Navigationseffekte, ViewModel-/Decorator-Lebensdauer, Snackbar, Scaffold und Persistenz bleiben unverändert. Die zentralen Helper-Tests verwenden ausschließlich technische serialisierbare Keys. Laufnachweise und Übergangsliste: [AP-7b.1-Prüfbericht](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
