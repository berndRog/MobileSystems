# A5_02_UsedCarsRoom3

## Zielsetzung und Voraussetzungen

**A5_02 baut auf A5_01 auf und erweitert das Room-Beispiel um zwei Tabellen und Beziehungen.** Im Mittelpunkt stehen eine **1:N-Beziehung zwischen Person und Car** für Verkäufer und eine **m:n-Beziehung zwischen Person und Car über TDrive** für Testfahrten.

Vorausgesetzt werden Room-Entities, Primary Keys, DAOs, SQL-Abfragen, DTO-/Domain-Mapping, Repositories und der Koin-Datenbankcontainer aus A5_01. Bestehende UI, Navigation, Effects und Bildinfrastruktur bilden den Anwendungsrahmen.

## Lernziele

Nach der Bearbeitung können Studierende:

- Eine 1:N-Beziehung mit Fremdschlüssel auf der N-Seite modellieren und Verkäufer von Testfahrtteilnehmern unterscheiden.
- Eine m:n-Beziehung durch eine Zuordnungs-Entity mit eigenen Attributen auflösen.
- Fremdschlüssel, Indizes, Eindeutigkeit, Nullability und `ForeignKey.RESTRICT` erklären.
- JOIN-Abfragen lesen und Room-Multimap-Ergebnisse vom Typ `Map<PersonDto, List<CarDto>>` interpretieren.
- Erklären, wie drei Tabellen und DAOs über Dependency Injection dieselbe Datenbank verwenden.
- Prüfen, dass Verkäufer- und Testfahrtabfragen unterschiedlichen Beziehungen folgen.

## Relationales Modell

```mermaid
erDiagram
    Person o|--o{ Car : "Verkaeufer (nullable personId)"
    Person ||--o{ TDrive : Teilnehmer
    Car ||--o{ TDrive : Fahrzeug
```

### 1:N: Verkäufer und Fahrzeuge

`CarDto.personId` verweist auf `PersonDto.id`. Eine Person kann Verkäufer mehrerer Fahrzeuge sein; ein Fahrzeug verweist auf höchstens einen Verkäufer. **Die aktuelle Spalte ist nullable (`String?`)**; die Datenbank erlaubt deshalb auch ein Fahrzeug ohne zugeordneten Verkäufer. Ein gesetzter Wert muss auf eine vorhandene Person verweisen.

`CarDto` definiert den Fremdschlüssel und einen Index auf `personId`. Die Verkäuferzuordnung liegt in `Car`; in der Person-Zeile wird keine Liste von Fahrzeug-IDs gespeichert.

### m:n: Personen und Fahrzeuge über Testfahrten

Eine Person kann mehrere Fahrzeuge probefahren; ein Fahrzeug kann von mehreren Personen probegefahren werden. `TDriveDto` bildet jeweils eine konkrete Testfahrt ab:

| Spalte | Aufgabe |
| --- | --- |
| `id` | Primary Key zur Identifikation der Testfahrt |
| `personId` | Erforderlicher Fremdschlüssel zum Teilnehmer |
| `carId` | Erforderlicher Fremdschlüssel zum Fahrzeug |
| `start` | Beginn der Testfahrt (`Instant`) |
| `isCompleted` | Abschlussstatus |

TDrive ist eine Zuordnungs-Entity mit eigenen Daten. Ihr Teilnehmer ist unabhängig vom Verkäufer des Fahrzeugs. Beispiel: Anna verkauft einen Golf und einen Passat; Clara fährt den Golf probe. Der Golf erscheint in Annas Verkäuferabfrage und Claras Testfahrtabfrage.

Ein eindeutiger Index auf **`personId, carId, start`** verhindert doppelte Einträge dieser Kombination. Dieselbe Person kann dasselbe Fahrzeug zu unterschiedlichen Startzeitpunkten probefahren. Separate Indizes unterstützen beide Fremdschlüsselspalten.

## Abfragen und Integrität

| DAO-Operation | Verfolgte Beziehung |
| --- | --- |
| `ICarDao.findByPersonId()` | Fahrzeuge eines Verkäufers |
| `IPersonDao.findByIdWithCars()` | JOIN Person → Car über `Car.personId` |
| `IPersonDao.findWithTestDriveCars()` | JOIN Person → TDrive → Car über Teilnehmer- und Fahrzeug-ID |

Die beiden JOIN-Abfragen im Person-DAO liefern `Map<PersonDto, List<CarDto>>`. Es sind INNER JOINs: Ohne passende verknüpfte Datensätze entsteht eine leere Map statt eines Eintrags mit leerer Liste. Die Testfahrtabfrage liefert Fahrzeuge; die eigenen Attribute von TDrive sind über `ITDriveDao` verfügbar.

Alle definierten Fremdschlüssel verwenden `RESTRICT`. Eine referenzierte Person oder ein referenziertes Fahrzeug kann nicht einfach gelöscht werden, solange abhängige Datensätze bestehen. Die Löschreihenfolge muss Verkäuferzuordnungen und Testfahrten berücksichtigen. Das ist referenzielle Integrität und nicht lediglich eine UI-Validierungsregel.

## Datenbank und DI-Container

`AppDatabase` registriert `PersonDto`, `CarDto` und `TDriveDto` und stellt `createPersonDao()`, `createCarDao()` sowie `createTDriveDao()` bereit. Column Converter verarbeiten die Bildpfadliste des Fahrzeugs und den `Instant` von TDrive.

In `di/appModules.kt` registriert Koin eine `single<AppDatabase>`, drei daraus bezogene DAO-Singletons und drei Repository-Bindings. `get<AppDatabase>()` löst die gemeinsame Datenbank auf; Constructor Injection versorgt jedes Repository mit seinem DAO. Domain-Entities und UI bleiben von annotierten Persistenzmodellen getrennt.

## Formularzustände und ReadModels

Die Editoren für Person, Car und TDrive verwalten eigene Formularzustände. Texteingaben bleiben während der Bearbeitung unverändert; Save normalisiert und validiert einen Snapshot vor der Persistierung. ReadModels liefern Projektionen für Listen und Auswahlfelder einschließlich zugehöriger Verkäufer-, Teilnehmer- und Fahrzeugdaten. Entity-Repositories und Use Cases übernehmen Persistenz und Bildoperationen. Die oben beschriebenen Room-Beziehungen und Integritätsregeln bleiben unverändert.

## Gemeinsamer Navigationsstandard

Die Navigation-3-Architektur folgt der abgeschlossenen A5_11-Referenz. Navigationszustand, Navigationsoperationen und Darstellung haben getrennte Verantwortlichkeiten:

```text
ui/navigation/
├── NavigationState.kt
├── Navigator.kt
├── RememberNavKey.kt
├── NavigationEntries.kt
├── NavigationKeys.kt
├── TopLevelKey.kt
├── BackStackOperations.kt
└── comp/
    ├── AppNavigation.kt
    ├── AppNavDisplay.kt
    └── AppBottomNavigation.kt
```

| Komponente | Verantwortung |
|---|---|
| AppNavigation | App-spezifische Keys, ViewModels, Callbacks und gemeinsamer Snackbar-Zustand/Controller |
| NavigationState | Drei unabhängige Historien, ausgewählter TopLevelKey, PopReason und reaktive lesende Abfragen |
| Navigator | Bereichsauswahl, geschütztes Push/Pop, System Back und Navigationslogging |
| RememberNavKey | Typisierte Serialisierung der Auswahl und Saveable-State-Wiederherstellung |
| NavigationEntries | Dauerhafte Decorators je Historie und Zusammensetzung der dargestellten Entries |
| AppNavDisplay | NavDisplay, Transitionen, Predictive Back und Activity-Exit-Callback |

AppNavigation erzeugt NavigationState und den zugehörigen Navigator intern mit remember. NavigationKeys definiert PeopleKey, CarsKey und TDrivesKey in dieser Reihenfolge. People ist die Startdestination. Jede Wurzel liefert ein Icon und eine Beschriftung über Getter ohne Backing Fields; diese UI-Eigenschaften werden nicht serialisiert. Die Reihenfolge bleibt statisch: Sie definiert BottomNavigation, Startdestination und stabile Kompositionspositionen gespeicherter Backstacks und Decorators. Eine Umordnung zwischen App-Versionen erfordert eigene Migrationsarbeit.

Die Auswahl wird direkt als MutableState<TopLevelKey> gespeichert, unabhängig von einem numerischen Tab-Index. rememberNavKey verwendet rememberSerializable und TopLevelKeyStateSerializer mit NavKeySerializer. Ein lesbarer restaurierter Key, der keine zulässige Top-Level-Destination ist, fällt auf People zurück. rememberNavBackStack erhält jede Historie einschließlich serialisierter Besuchs-IDs. Saveable-State-Tests prüfen die Wiederherstellung; sie belegen keinen vollständigen Android-Process-Death-Ablauf.

Öffentliche Stack-Abfragen liefern stabile, unveränderbare lebende Ansichten. Veränderbare Stacks und Setter bleiben modul-intern. Navigator prüft Besitzer-Historie und aktuellen Besuch, bevor BackStackOperations etwas verändert. Inaktive Besitzer, entfernte Besuche und überholte Callbacks werden ohne Änderung des PopReason abgewiesen. Keys verwenden Wertgleichheit einschließlich entryId; jeder neue PersonKey, CarKey oder TDriveKey erhält eine eigene Besuchs-ID. Die Fach-ID identifiziert die Entität, entryId den Formularbesuch und dessen ViewModelStore.

AppNavigation bindet einen EntryProvider an jeden tatsächlichen Besitzer. Der Besitzer bezeichnet die Navigationshistorie, nicht den Typ der dargestellten Entität. Die bestehenden Pfade bleiben erhalten:
- Personenliste → neue oder vorhandene Person.
- Fahrzeugliste → neues oder vorhandenes Fahrzeug.
- Probefahrtenliste → neue oder vorhandene Probefahrt.
- Person → Fahrzeug in derselben People-Historie → Zurück zum unveränderten Personenformular.

Personen-/Fahrzeugauswahl in bestehenden fachlichen Selektoren bleibt in Dialogen beziehungsweise Sheets; sie erzeugt keine zusätzlichen Navigationsziele. Save und Cancel führen zum Vorgänger der Besitzer-Historie. Akzeptiertes erfolgreiches Closing nach Persistenz-/Bildsession-Verarbeitung verwendet SAVE, akzeptiertes Cancel verwendet CANCEL. Fehler und Busy-Sperren verhindern das Closing. Toolbar-Back und die bestehenden fachlichen Back-Handler behalten ihre Validierungs-/Session-Regeln. Abgeschlossenes System-/Predictive-Back verwendet CANCEL; ein Gestenabbruch verändert weder Historie noch Grund. System Back an Cars-/TestDrives-Wurzeln führt zu People, ohne andere Historien zu leeren. Erst Back an der People-Wurzel fordert das Beenden der Activity an. Reselect erhält keine neue Reset- oder Pop-Regel.

NavigationEntries dekoriert **alle drei Historien bei jeder Komposition**, einschließlich der verdeckten dritten Historie. Jede besitzt eigene SaveableStateHolder- und ViewModelStore-Decorators. Bei People-Auswahl wird dessen vollständige Historie dargestellt; andernfalls steht diese vollständig vor der ausgewählten Historie. Damit bleibt die People-Vorgängerszene für Predictive Back erhalten, ohne verdeckte Historien zu zerstören. Die Besitzerbindung bleibt für jeden Entry erhalten.

Die drei Listen-ViewModels werden oberhalb von AppNavDisplay erzeugt und überleben Detailbesuche und Bereichswechsel. Detail-ViewModels entstehen in ihren dekorierten Entries mit den bestehenden fachlichen Koin-ID-Parametern. Verdeckte Entries behalten ihre Stores; ein Pop gibt den Store frei, ein neuer Besuch erhält ein neues Detail-ViewModel. Repositories, Room, ReadModels, Use Cases und fachliches MVI-Verhalten bleiben unverändert.

Alle sechs Adapter behalten ihre eigenen Scaffolds, Toolbar-/System-Insets und aktiven SnackbarHost. Nur die drei Listen besitzen AppBottomNavigation und FAB-Slots. Details/Formulare haben keine BottomNavigation und werden über Zurück oder akzeptiertes Save/Cancel verlassen. Detail-Scaffolds behalten imePadding; innerPadding wird einmal angewendet und konsumiert an den Screen weitergegeben. Es entstehen weder äußeres Scaffold noch manuelle Snackbar-/FAB-/IME-Abstände.

Gemeinsamer SnackbarHostState und Controller-Scope bleiben oberhalb der Zielkomposition. Aktuelle Meldung, wartende Meldungen und ursprüngliche Entitäts-Action-Callbacks überleben Navigation. Nur der oberste Besuch der ausgewählten Historie komponiert einen Host, auch während Transitionen und der People-Präfix-Komposition. Material 3 positioniert die Snackbar relativ zu lokalem FAB, BottomNavigation und IME. Bei Hostwechsel startet der vollständige Anzeige-Timeout erneut; diese akzeptierte Verlängerung benötigt keine eigene Queue. Kamera-/Galerie-Handler und Bildsession-Regeln bleiben unverändert.

Der Navigationscode folgt den Referenzkonventionen: drei Leerzeichen, mehrzeilige Deklarationen ab zwei Parametern, Trailing Commas, hilfreiche Named Arguments, kurze englische Erläuterungen und deutsche Didaktikblöcke. Die zehn gemeinsamen Produktionsdateien entsprechen A5_11; NavigationKeys und AppNavigation bleiben app-spezifisch. Der bisherige separate AppNavEntryProvider und die Top-Level-Item-Wrapper entfallen.

Lokale Navigationstests prüfen Zustand, Operationen, Logging, Besuchsidentität aller drei Entitätstypen, restaurierte Keys, Root-Schutz und fachbereichsübergreifende Besitzerbindung. Compose-Tests für BottomNavigation, tatsächliche StateRestorationTester-Wiederherstellung und Decorator-/ViewModel-Lebensdauer laufen instrumentiert mit den vorhandenen A5_02-Abhängigkeiten; zusätzliche Dependencies sind nicht nötig. Sie berücksichtigen die sonst unsichtbare dritte Historie, Scroll-/Saveable-State-Erhaltung, Store-Freigabe nach Pop und neue Besuche.

Die bestehenden Methoden von AppNavigationLayoutTest bleiben erhalten und verwenden isolierte Datenports mit echten Adaptern/ViewModels. Abgedeckt sind BottomNavigation nur auf Listen, Person → Fahrzeug → unveränderte Person, verspätete Effects, Snackbar-Queue/Actions und Host-Eindeutigkeit, Tastaturgeometrie, Save/Cancel, Retry und Picker-Rückgabe. Die bekannte sporadische Methode allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar bleibt unverändert. Ein erfolgreicher Lauf belegt keine dauerhafte Behebung ihres gelegentlichen Timeouts; die gezielte Untersuchung gehört zu AP 5b.

## Effect-Verarbeitung

People-, Cars- und TDrives-ViewModels verwenden den EffectDispatcher aus Shared. launchShowError und launchEmit starten Versand aus Intents; showError, showMessage und emit bleiben in laufenden Operationen. Erfolgsnachricht und Navigation bleiben sequenziell. ShowCars, Auswahlzustände und Löschbestätigungen bleiben fachliche Bestandteile des Features. Persistente Ladefehler werden weiter lokalisiert im UiState gespeichert. Die vorhandene Persistenz-, Bild- und Result-Verarbeitung bleibt erhalten; Save-Guards werden auch bei abgebrochenem Versand zurückgesetzt. Bereits protokolliertes technisches Cleanup wird nicht erneut geloggt.

## Didaktischer Ansatz und Lernpfad

Verkäuferzuordnung und Testfahrtteilnahme werden konsequent auseinandergehalten:

1. **Beziehungen zeichnen:** Primary-/Foreign-Keys markieren und N-Seite sowie Zuordnungs-Entity bestimmen.
2. **Beispiel aufbauen:** Zwei Fahrzeuge einem Verkäufer und eine Testfahrt einer anderen Person zuordnen. Ergebnisse beider Person-DAO-Abfragen vorhersagen.
3. **JOINs verfolgen:** Erklären, warum `Car.personId` und `TDrive.personId` unterschiedliche Fragen beantworten.
4. **Constraints diskutieren:** Ergebnisse bei ungültigen Fremdschlüsseln, doppelter Testfahrt und gesperrtem Löschen vorhersagen. Vorgesehene Verkäuferzuordnung und nullable Schema unterscheiden.
5. **Beziehungstests lesen:** `UsedCarsRelationshipTest` untersucht Verkäuferfilterung und beide Multimap-Abfragen mit einer In-Memory-Room-Datenbank. `RoomRelationsTest` trennt Verkäufer- und Fahrergebnisse ausdrücklich.

Als Lernnachweis eignen sich ER-Diagramm, Beispieldatenbestand und erwartete Ergebnisse der Verkäufer-/Testfahrtabfragen. Neu im Mittelpunkt stehen Beziehungen, JOINs und Integrität; Bildverwaltung und UI-Architektur unterstützen das Beispiel.

Quellcodebasis: [MobileSystems, Revision 6e82a97](https://github.com/berndRog/MobileSystems/tree/6e82a973e40dfe863076ac227a70fca73396e8b4/A5_02_UsedCarsRoom3).

## Gemeinsame Navigationskomponenten in Shared – AP 7b.1

NavigationAnimations und PopReason liegen ausschließlich unter Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter-, SAVE-, CANCEL- und Predictive-Transitionen sind unverändert; die Anwendung liefert weiterhin ihre bisherige Animationsdauer.

BackStackOperations liegt zusätzlich als internal-Helfer in Shared. Die unveränderte lokale Kopie und ihre Tests bleiben bis AP 7b.2 (Single) bzw. AP 7b.3 (Multiple), weil lokale Navigatoren keine internen Shared-Funktionen aufrufen dürfen. Die lokale Dateistruktur oben enthält deshalb zwei Dateien weniger. Die vollständige State-/Navigator-/Display-Auslagerung ist noch nicht erfolgt; AppTiming-Injection und konkrete Keys bleiben vorläufig lokal.

Fachliches Closing, Navigationseffekte, ViewModel-/Decorator-Lebensdauer, Snackbar, Scaffold und Persistenz bleiben unverändert. Die zentralen Helper-Tests verwenden ausschließlich technische serialisierbare Keys. Laufnachweise und Übergangsliste: [AP-7b.1-Prüfbericht](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
