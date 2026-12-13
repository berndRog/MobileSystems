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

## Multiple-Backstack-Navigation in Shared

Lokal verbleiben ausschließlich die konkreten Keys und die fachliche Verdrahtung:

```text
ui/navigation/
├── NavigationKeys.kt
└── comp/
    └── AppNavigation.kt
```

Shared besitzt die gemeinsamen BackStackOperations, NavigationAnimations und PopReason sowie sieben Multiple-Komponenten: MultiNavigationState, MultiNavigator, MultiNavDisplay, NavigationEntries, RememberNavKey, TopLevelKey und AppBottomNavigation. Die getrennte Single-Variante bleibt eigenständig; Persistenzdetails gehören nicht in die Navigation.

AppNavigation übergibt die statische geordnete topLevelKeys-Liste an rememberMultiNavigationState und die AppTiming-Animationsdauer ausdrücklich an MultiNavDisplay. Der erste Key ist die Startdestination. TopLevelKey ist ein offener technischer Vertrag mit einem Icon und labelRes; konkrete Serializable-Keys, Resource-Getter, Reihenfolge und Visit-IDs bleiben in der Anwendung.

MultiNavigationState stellt unveränderbare reaktive Stack-Ansichten bereit. Mutation und PopReason-Setter bleiben Shared-intern. MultiNavigator prüft den tatsächlichen Owner und den vollständigen auslösenden Visit beim Callback-Aufruf. Verdeckte, entfernte, fremde oder veraltete Visits dürfen keine Historie verändern. Abgewiesene fachliche Pops verändern auch PopReason nicht. Tabwechsel und erneute Tab-Auswahl erhalten alle Historien.

System Back poppt zuerst im ausgewählten Stack. An einer anderen Tab-Wurzel wechselt es zum erhaltenen Start-Stack, ohne andere Historien zu löschen. Erst dessen Root liefert false für das vorhandene Activity-Exit-Verhalten. Dabei bleibt die bisherige CANCEL-Regel der Multiple-Variante erhalten; sie wird nicht künstlich an Single angeglichen.

Die Auswahl wird als typisierter Key gespeichert, niemals als Index. rememberSerializable delegiert über einen konfigurationsgebundenen Serializer an den Android-NavKeySerializer. Lesbare, aber unzulässige Top-Level- oder Detail-Keys fallen auf die Startdestination zurück. Beschädigte Daten werden nicht pauschal verschluckt. Die konkrete App-Key-Serialisierung über die Shared-Modulgrenze wird in NavigationRestorationTest mit der öffentlichen Factory und MultiNavigator geprüft. Das ist Saveable-State-Restore, kein vollständiger Process-Death-Nachweis.

NavigationEntries dekoriert dauerhaft sämtliche Backstacks unabhängig: eigener SaveableStateHolder und ViewModelStore je Stack, auch bei inaktiven Bereichen. Der gesamte Start-Stack bildet das Präfix vor einem ausgewählten anderen Stack. Damit bleiben Owner, Formulare, Scrollpositionen und Entry-ViewModels erhalten; gepoppte Stores werden freigegeben und neue Visits erhalten neue Stores. MultiNavDisplay verbindet diese Entries mit den bestehenden Save-/Cancel-/Predictive-Transitionen und dem Back-Callback.

AppNavigation hält die Listen-ViewModels oberhalb der Entries und löst Detail-ViewModels innerhalb ihrer dekorierten Entries auf. Gemeinsamer SnackbarHostState und langlebiger SnackbarController bleiben lokal oberhalb der Ziele. Adapter behalten eigene Scaffolds, TopAppBars, FABs, IME und Insets; nur der aktive Entry komponiert einen SnackbarHost. BottomNavigation bleibt zustandslos und ausschließlich auf Listen; ihre Liste, Auswahl und Callbacks werden explizit übergeben. Nachrichten und Bestätigungs-Actions behalten ihren ursprünglichen fachlichen Kontext.

Zentrale technische Tests liegen in Shared. App-spezifische Keys, Pfade, fachliche Effects, Save/Cancel, Snackbar, Geometrie und Gesten bleiben in den Anwendungstests. [Aktuelle Prüfungen, Einschränkungen und Bilanz](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b3.md).

People, Cars und TDrives behalten ihre unabhängigen Historien. Person → Car bleibt im ursprünglichen People-Stack; Back kehrt zum unveränderten Personenformular zurück. Room-ReadModels bleiben reaktiv. NavigationPathsTest prüft diese fachlichen Pfade instrumentiert mit der öffentlichen Shared-Factory.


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

Navigations-Abnahme AP 7b.4: 13 technische Shared-Dateien, je zwei lokale Integrationsdateien pro Referenzanwendung. Technische Tests liegen in Shared; echte App-Key-Restoration, fachliche Pfade und Layout-/Gestenfälle bleiben lokal. Aktuelle Laufzahlen und offene Befunde: [AP 7b.4](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b4.md).
