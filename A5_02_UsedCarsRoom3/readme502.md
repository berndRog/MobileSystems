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

## Multiple-backstack navigation in Shared

Only concrete keys and feature integration remain local:

```text
ui/navigation/
├── NavigationKeys.kt
└── comp/
    └── AppNavigation.kt
```

Shared owns BackStackOperations, NavigationAnimations and PopReason plus seven multiple-backstack components: MultiNavigationState, MultiNavigator, MultiNavDisplay, NavigationEntries, RememberNavKey, TopLevelKey and AppBottomNavigation. Single remains a separate variant; persistence details never enter navigation.

AppNavigation explicitly passes the static ordered topLevelKeys list to rememberMultiNavigationState and the AppTiming animation duration to MultiNavDisplay. The first key is the start destination. TopLevelKey is an open technical interface with one icon and labelRes; concrete Serializable keys, resource getters, ordering and visit identities stay in the application.

MultiNavigationState exposes immutable reactive stack views. Mutation and the PopReason setter remain Shared-internal. MultiNavigator checks the actual owner and complete originating visit when callbacks execute. Covered, removed, foreign or obsolete visits cannot change any history. Rejected feature pops also preserve PopReason. Tab changes and reselect retain all histories.

System Back first pops the selected stack. At another tab root it returns to the preserved start stack without clearing other histories. Only the start root returns false for existing Activity exit behavior. The multiple variant keeps its existing CANCEL semantics; it is not forced into Single behavior.

Selection is saved as a typed key, never an index. rememberSerializable delegates to Android NavKeySerializer through a configuration-bound serializer. Readable but unconfigured root or detail keys fall back to the start destination; corrupt data is not swallowed. NavigationRestorationTest exercises actual application keys across the Shared module boundary using the public factory and MultiNavigator. This proves saveable-state restoration, not complete process-death coverage.

NavigationEntries permanently decorates every history independently, with a SaveableStateHolder and ViewModelStore per stack, including inactive areas. The entire start stack prefixes another selected history. Owners, form state, scroll position and entry ViewModels survive transitions; popped stores are released and new visits receive new stores. MultiNavDisplay connects these entries to existing save/cancel/predictive transitions and the Back callback.

AppNavigation keeps list ViewModels above entries and resolves detail ViewModels inside their decorated entries. Shared SnackbarHostState and a long-lived SnackbarController stay locally above destinations. Adapters keep their scaffolds, top bars, FAB, IME and insets; only the active entry composes a SnackbarHost. Stateless BottomNavigation remains on lists only and receives its keys, selection and callbacks explicitly. Messages and confirmation actions retain their original feature context.

Technical tests are centralized in Shared. App keys, paths, feature effects, save/cancel, Snackbar, geometry and gesture assertions remain in application tests. [Current checks, limitations and measured balance](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b3.md).

People, Cars and TDrives retain independent histories. Person → Car stays in the original People stack; Back returns to the preserved person form. Room read models stay reactive. NavigationPathsTest verifies these feature paths on-device using the public Shared factory.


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

Navigation acceptance AP 7b.4: 13 technical Shared files and two local integration files per reference application. Technical tests are centralized; actual app-key restoration, feature paths and layout/gesture checks stay local. Current results and remaining findings: [AP 7b.4](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b4.md).
