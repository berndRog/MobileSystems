# A5_02_UsedCarsRoom3

## Purpose and prerequisites

**A5_02 builds on A5_01 and extends the single-table Room example with relationships.** The focus is a **1:N relationship between Person and Car** for sellers and a **many-to-many relationship between Person and Car through TDrive** for test drives.

Students should understand Room entities, primary keys, DAOs, SQL queries, DTO/Domain mapping, repositories, and the Koin database container from A5_01. Existing UI, navigation, effects, and image infrastructure provide the application context.

## Learning objectives

After studying the module, students should be able to:

- Model 1:N using a foreign key on the N side and distinguish seller from test-drive participant.
- Resolve an m:n relationship through an association entity with its own attributes.
- Explain foreign keys, indexes, uniqueness, nullability, and `ForeignKey.RESTRICT`.
- Read JOIN queries and interpret Room multimap results of type `Map<PersonDto, List<CarDto>>`.
- Explain how three tables and DAOs share one database through dependency injection.
- Verify that seller queries and test-drive queries follow different relationships.

## Relational model

```mermaid
erDiagram
    Person o|--o{ Car : "seller (nullable personId)"
    Person ||--o{ TDrive : participant
    Car ||--o{ TDrive : vehicle
```

### 1:N: seller and cars

`CarDto.personId` references `PersonDto.id`. One person can be the seller of several cars; a car references at most one seller. **The current column is nullable (`String?`)**, so the database also permits a car without an assigned seller. A non-null value must reference an existing person.

`CarDto` declares the foreign key and an index on `personId`. The seller relationship belongs to `Car`; no list of car IDs is stored in the Person row.

### m:n: people and cars through test drives

A person can test-drive several cars, and a car can be test-driven by several people. `TDriveDto` represents each test-drive event:

| Column | Role |
| --- | --- |
| `id` | Primary key identifying the test drive |
| `personId` | Required foreign key to the participant |
| `carId` | Required foreign key to the vehicle |
| `start` | Test-drive start time (`Instant`) |
| `isCompleted` | Completion status |

TDrive is an association entity with its own data. Its participant is independent of the car's seller. For example, Anna sells a Golf and a Passat; Clara test-drives the Golf. The Golf belongs to Anna's seller query and Clara's test-drive query.

A unique index on **`personId, carId, start`** prevents duplicate entries for that combination. The same person can test-drive the same car at different start times. Separate indexes support both foreign-key columns.

## Queries and integrity

| DAO operation | Relationship followed |
| --- | --- |
| `ICarDao.findByPersonId()` | Cars assigned to one seller |
| `IPersonDao.findByIdWithCars()` | JOIN Person → Car using `Car.personId` |
| `IPersonDao.findWithTestDriveCars()` | JOIN Person → TDrive → Car using participant and vehicle IDs |

The two Person DAO JOIN queries return `Map<PersonDto, List<CarDto>>`. They use INNER JOINs: a person without matching related records produces an empty map, rather than an entry with an empty list. The test-drive query returns cars, while TDrive's own attributes remain available through `ITDriveDao`.

All declared foreign keys use `RESTRICT`. A referenced person or car cannot simply be deleted while dependent records remain. Deletion order must respect both seller assignments and test drives. This is part of referential integrity, not only a UI validation rule.

## Database and DI container

`AppDatabase` registers `PersonDto`, `CarDto`, and `TDriveDto` and exposes `createPersonDao()`, `createCarDao()`, and `createTDriveDao()`. Column converters handle the car's image-path list and TDrive's `Instant`.

In `di/appModules.kt`, Koin registers one `single<AppDatabase>`, three DAO singletons obtained from that database, and three repository bindings. `get<AppDatabase>()` resolves the common database; constructor injection supplies each repository with its DAO. Domain entities and UI remain separate from annotated persistence models.

## Form state and read models

Person, Car, and TDrive editors keep their own form state. Text input remains unchanged during editing; Save normalizes and validates a snapshot before persistence. Read models provide projections for lists and selection fields, including related seller, participant, and vehicle data. Entity repositories and use cases handle persistence and image operations. The Room relationships and integrity rules above remain unchanged.

## Common navigation standard

The Navigation 3 architecture follows the completed A5_11 reference. Navigation state, navigation operations and presentation have separate responsibilities:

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

| Component | Responsibility |
|---|---|
| AppNavigation | App-specific Keys, ViewModels, callbacks and shared snackbar state/controller |
| NavigationState | Three independent histories, selected TopLevelKey, PopReason and reactive read-only queries |
| Navigator | Tab selection, guarded push/pop, System Back and navigation logging |
| RememberNavKey | Typed selection serialization and saveable-state restoration |
| NavigationEntries | Permanent per-history decorators and composition of displayed entries |
| AppNavDisplay | NavDisplay, transitions, Predictive Back and the Activity-exit callback |

AppNavigation internally remembers NavigationState and its Navigator. NavigationKeys defines PeopleKey, CarsKey and TDrivesKey in that order. People is the start destination. Each root supplies one icon and label through getters without backing fields; these UI properties are not serialized. The order must remain static: it defines the bottom bar, the start destination and stable composition positions for saved back stacks and decorators. Reordering histories between app versions requires separate migration work.

The selected destination is saved directly as MutableState<TopLevelKey>, independently of a numeric tab index. rememberNavKey uses rememberSerializable and TopLevelKeyStateSerializer, delegating to NavKeySerializer. A readable restored key that is not an allowed top-level destination falls back to People. rememberNavBackStack retains each history, including serialized detail visit IDs. Saveable-state tests verify restoration; they do not prove complete Android process-death recovery.

Public stack queries expose stable, unmodifiable live views. Mutable stacks and setters remain module-internal. Navigator checks both the owning history and its current visit before changing anything through BackStackOperations. An inactive owner, removed visit or superseded callback is rejected without changing PopReason. Keys use value equality, including entryId; each new PersonKey, CarKey or TDriveKey receives its own visit ID. The entity ID identifies the business object, while entryId identifies the editor visit and its ViewModelStore.

AppNavigation binds an EntryProvider to each actual owner. The owner is the navigation history, not the type of the displayed entity. The existing routes remain:
- People list → new or existing Person.
- Cars list → new or existing Car.
- Test drives list → new or existing TDrive.
- Person → Car in the same People history → Back to the unchanged Person editor.

Person/car choices inside the existing feature selectors remain dialogs or sheets; they do not create extra navigation destinations. Save and Cancel return to the preceding entry of the owning history. Accepted successful closing after persistence/image-session work uses SAVE; accepted Cancel uses CANCEL. Failure and busy guards prevent closing. Toolbar Back and the existing feature Back handlers retain their validation/session behavior. Completed System/Predictive Back uses CANCEL; cancelling a predictive gesture changes neither history nor reason. System Back at Cars/TestDrives roots returns to People without clearing another history. Only Back at the People root requests Activity exit. Reselect introduces no new reset or pop behavior.

NavigationEntries decorates **all three histories on every composition**, including the hidden third history. Each owns independent SaveableStateHolder and ViewModelStore decorators. When People is selected, its full history is displayed; otherwise its full history prefixes the selected history. This supplies the preceding People scene for Predictive Back without destroying any hidden history. Owner binding is retained for every entry.

The three list ViewModels are created above AppNavDisplay and survive detail visits and tab changes. Detail ViewModels are created inside their decorated entries with the existing Koin entity-ID parameters. Hidden entries retain their stores; popping an entry releases its store, and a new visit creates a new detail ViewModel. Repositories, Room, read models, use cases and feature MVI behavior remain unchanged.

All six adapters retain their own Scaffolds, toolbar/system insets and active SnackbarHost. Only the three lists own AppBottomNavigation and FAB slots. Details/forms have no bottom bar and are left through Back or accepted Save/Cancel. Detail Scaffolds retain imePadding; the screen receives and consumes innerPadding once. No outer Scaffold or manual snackbar/FAB/keyboard offsets are introduced.

The shared SnackbarHostState and controller scope remain above destination composition. Current messages, queued messages and original entity action callbacks survive navigation. Only the selected history's top visit composes a host, including during transitions and People-prefix composition. Material 3 positions the snackbar relative to the local FAB, bottom bar and IME. Moving a message between hosts restarts its full display timeout; this accepted extension needs no custom queue. Camera/gallery handlers and image-session rules are unchanged.

Navigation code follows the reference conventions: three-space indentation, multiline declarations from two parameters, trailing commas, helpful named arguments, short English explanatory comments and German didactic blocks. The ten common production files match A5_11; NavigationKeys and AppNavigation remain app-specific. The old separate AppNavEntryProvider and top-level item wrappers are removed.

Local navigation tests cover state, operations, logging, all three entity visit identities, restored keys, root protection and cross-feature ownership. Compose tests for bottom navigation, actual StateRestorationTester restoration and decorator/ViewModel lifetime run as instrumented tests using A5_02's existing dependencies; no additional dependencies are required. They include the otherwise invisible third history, scroll/saveable state retention, store release after pop and new visits.

The existing AppNavigationLayoutTest methods remain intact and use isolated data ports with real adapters/ViewModels. Their coverage includes list-only bars, Person → Car → unchanged Person, late effects, snackbar queue/actions and host uniqueness, keyboard geometry, Save/Cancel, retry and picker-result delivery. The known sporadic method allDetailsSaveWithKeyboardOpen_andSnackbarSurvivesNavigationAboveFabAndBar remains unchanged. One successful run does not establish that its intermittent timeout has been fixed; targeted investigation belongs to AP 5b.

## Effect handling

People, Cars, and TDrives ViewModels use Shared's EffectDispatcher. launchShowError and launchEmit start delivery from intents; showError, showMessage, and emit stay in running operations. Success messages precede navigation. ShowCars, selection state, and delete confirmations remain feature responsibilities. Persistent load failures are still localized in UiState. Persistence, image processing, and Result handling remain intact; save guards are also reset when delivery is cancelled. Technical cleanup already logged by its owner is not logged again.

## Didactic approach and learning path

Keep seller assignment and test-drive participation distinct throughout:

1. **Draw the relationships:** Mark primary/foreign keys and identify the N side and the association entity.
2. **Build an example:** Assign two cars to one seller and a test drive to another person. Predict both Person DAO query results.
3. **Trace the JOINs:** Explain why `Car.personId` and `TDrive.personId` answer different questions.
4. **Discuss constraints:** Predict invalid foreign-key, duplicate test-drive, and restricted-delete outcomes. Distinguish the intended seller assignment from the nullable schema.
5. **Read relationship tests:** `UsedCarsRelationshipTest` exercises seller filtering and both multimap queries on an in-memory Room database. `RoomRelationsTest` explicitly separates seller and driver results.

As a learning outcome, provide an ER diagram, one sample dataset, and expected seller/test-drive query results. Relationships, JOINs, and integrity are the new focus; image handling and UI architecture support the example.

Source basis: [MobileSystems, revision 6e82a97](https://github.com/berndRog/MobileSystems/tree/6e82a973e40dfe863076ac227a70fca73396e8b4/A5_02_UsedCarsRoom3).

## Shared navigation components – AP 7b.1

NavigationAnimations and PopReason now exist only under Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter, SAVE, CANCEL and predictive transitions are unchanged; each application still supplies its existing animation duration.

BackStackOperations is also present as an internal Shared helper. Its unchanged local copy and tests remain until AP 7b.2 (single) or AP 7b.3 (multiple), because local navigators cannot call Shared-internal functions. The local tree above therefore contains two fewer files. State, Navigator and Display have not yet moved; AppTiming injection and concrete keys remain local.

Feature closing, navigation effects, ViewModel/decorator lifetime, Snackbar, Scaffold and persistence remain unchanged. Central helper tests use only technical serializable keys. Execution evidence and temporary copies: [AP 7b.1 validation](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
