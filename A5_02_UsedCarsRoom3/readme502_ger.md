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

AppNavigation() erzeugt drei benannte Navigation-3-Backstacks, ausgewählten TopLevel und PopReason intern. SaveableState-/ViewModelStore-Decorators aller Historien bleiben an festen Kompositionsstellen erhalten. AppNavigator und AppNavigationState werden durch denselben ausdrücklichen Aufbau wie in A5_10/A5_11/A5_12 ersetzt. NavigationKeys und AppBottomNavigation verwenden dieselben Dateinamen; Bereichs-Icons und Beschriftungen bleiben Darstellungsdaten.

Jeder Stack bindet seinen AppNavEntryProvider(owner, backStack: List<NavKey>, selectedTopLevel: State<TopLevel>, ...). Der Provider liest nur diese lebende Sicht und meldet onNavigateTo(owner, from, destination) beziehungsweise onNavigateBack(owner, from, reason). Nur AppNavigation prüft ausgewählten Besitzer und auslösenden Besuch und ruft danach BackStackOperations.add/remove mit Root-Schutz und Logging auf. Detail-Keys behalten Fach-IDs und ergänzen serialisierte Besuchs-IDs. Wertgleiche restaurierte Keys funktionieren ohne Referenzgleichheit; alte Callbacks adressieren keinen fremden Besuch. Die Migration alter Formularzustände über diese Key-Schemaänderung ist nicht garantiert.

Person -> Fahrzeug bleibt in der People-Historie; Zurück führt zum unveränderten Personenformular. Cars-/TestDrives-Wurzeln führen zu People, ohne andere Stacks zu leeren. People-Entries bleiben diesen Historien vorangestellt, damit Navigation 3 an ihren Wurzeln den Vorgänger für Predictive Back behält. Root-Schutz erhält den Listen-Key und ist von Androids Standard-App-Back an der Gesamtwurzel zu unterscheiden.

Alle sechs Adapter besitzen Scaffolds, Standard-Insets von Toolbar/Systemleisten und einen aktiven SnackbarHost. Nur die drei Listen besitzen AppBottomNavigation und FAB-Slots. Formulare/Details haben keine BottomNavigation; vor einem Bereichswechsel werden sie über Zurück oder akzeptiertes Save/Cancel verlassen. Das ersetzt ausdrücklich den früheren Tabwechsel bei offenen Entwürfen. Detail-Scaffolds verwenden imePadding; innerPadding wird einmal angewendet und konsumiert und direkt an den Content übergeben. Boxen dienen tatsächlicher Fortschrittsausrichtung statt reiner Padding-Weitergabe. Äußeres Scaffold, FAB-Messungen und manuelle Snackbar-/IME-Abstände entfallen.

SnackbarHostState und Controller-Scope bleiben oberhalb von NavDisplay und erhalten aktuelle Meldung, Queue und ursprüngliche Entitäts-Action-Callbacks. Nur der oberste Besuch der ausgewählten Historie komponiert einen Host, auch wenn People-Präfix oder ausgehende Transitionen komponiert sind. Material 3 startet bei Hostwechseln den vollständigen Timeout erneut; diese Verlängerung wird ohne eigene Queue akzeptiert.

Erfolgreiches fachliches Closing nach Persistenz-/Session-Verarbeitung wird SAVE, akzeptiertes Cancel wird CANCEL. Fehler und Busy-Sperren lösen keinen Pop aus. Ein Predictive-Back-Abbruch verändert weder Stack noch Grund. Kamera-/Galerie-Handler und Bildsession-Regeln bleiben erhalten. Room, ReadModels, Repositories und Use Cases bleiben unverändert.

Layout-/Navigationstests verwenden isolierte Datenports und echte Adapter/ViewModels. Sie prüfen BottomNavigation nur auf Listen, Formular-Cancel/neue Besuche, Root-Rückkehr zu People, Person -> Fahrzeug -> unveränderte Person, gleiche Entitäten in verschiedenen Historien, verspätete Closing-Effects bei überlappenden Transitionen, einen aktiven Host, Queue/Actions, Tastaturgeometrie, Save/Cancel, Retry und Picker-Rückgabe. Operationstests prüfen restaurierte Besuchsidentität, Root-Schutz und protokolliertes Push/Pop.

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
