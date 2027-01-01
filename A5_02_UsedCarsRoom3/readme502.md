# A5_02_UsedCarsRoom3

English | [Deutsch](readme502_ger.md)

## Purpose and prerequisites

This project extends [A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501.md) with two tables. People sell cars, and people take cars for a test drive. The focus is on relationships in Room: one 1:N and one M:N relationship, foreign keys and JOINs.

The app has three tabs: people, cars and test drives. All three editors follow the same pattern as in A5_01.

Prerequisites are entity, DAO, repository and ReadModel from A5_01, basic SQL, and the editor with `EditorMode`.

## Learning objectives

- You can model a 1:N relationship with a foreign key.
- You can resolve an M:N relationship with a separate table.
- You can read values from several tables with JOIN and LEFT JOIN.
- You can explain the effect of `RESTRICT` and unique indices.
- You can explain when a use case is worthwhile.
- You can import several images and handle single failures.
- You can include several tabs with their own back stacks.
- You can open a second editor from an editor.

## Data model

```mermaid
erDiagram
    Person |o--o{ Car : sells
    Person ||--o{ TDrive : drives
    Car ||--o{ TDrive : "is driven"
```

| Table | Foreign keys | Meaning |
| --- | --- | --- |
| `Person` | none | Seller or driver |
| `Car` | `personId` (may be `null`) | Car with its seller |
| `TDrive` | `personId`, `carId` | Test drive with driver, car, start time and status |

**1:N, sellers and cars:** A person sells several cars. A car has at most one seller. The foreign key is therefore stored with the car. The column allows `null`, but the editor always requires a seller.

**M:N, drivers and cars:** A person drives several cars, and a car is driven by several people. This needs the table `TDrive`. It also contains values of its own: start time and status.

Seller and driver are two different roles. Ada sells a Golf. Grace takes it for a test drive. The Golf appears among the cars Ada offers and in the test drive of Grace.

## Rules and who checks them

| Rule | Checked by | Consequence |
| --- | --- | --- |
| Required fields are filled in | Validator | Message, no write |
| Seller, driver and car exist | Foreign key | Room rejects the write |
| A person with cars or test drives stays | `RESTRICT` | Room rejects the deletion |
| A car with test drives stays | `RESTRICT` | Room rejects the deletion |
| A car has only one test drive per start time | Unique index | Room rejects the write |
| More than 30 minutes lie between two test drives of a car | `TDriveUcSave` | Message with the next free time |

Every rule lives where it can be checked most reliably. The database always applies, even if a check is missing in the app. But an index cannot check a distance in time. That is the task of the use case.

The app does not check for test drives before deleting. It tries, and Room rejects the deletion. The repository turns this into `Result.failure`, and the list shows a message.

## Reading with JOINs

| DAO function | Question | Kind |
| --- | --- | --- |
| `observeAllWithSeller()` | Which cars are there, and who sells them? | LEFT JOIN, Flow |
| `observeAllWithDriverAndCar()` | Who drives which car, and when? | JOIN over three tables, Flow |
| `findByPersonId()` | Which cars does this person sell? | Filter, one-time |
| `findByIdWithCars()` | Person with the cars on offer | JOIN, multimap, tests only |
| `findWithTestDriveCars()` | Person with the cars driven | JOIN through `TDrive`, multimap, tests only |

A JOIN returns only rows that have a partner. The LEFT JOIN also keeps cars without a seller.

A multimap has the type `Map<PersonDto, List<CarDto>>`. Room groups the rows of one person. If the person has no cars, the map is empty.

Room observes all tables of a query. If you change the name of a seller, the list of cars changes too.

## A use case for the test drive

The ViewModel stores people and cars directly through the repository, because one write is enough. A test drive needs several steps:

1. Read all test drives of the car.
2. Check the distance to the requested start time.
3. Only then write.

`TDriveUcSave` keeps these steps together. If the car is taken, it returns a `CarAlreadyBookedException` with the next free start time.

| Booked | Requested | Result |
| --- | --- | --- |
| 15:00 | 14:29 | stored |
| 15:00 | 14:30 to 15:30 | rejected, available from 15:31 |
| 15:00 | 15:31 | stored |
| 15:00 and 15:31 | 15:10 | rejected, available from 16:02 |

The use case returns an `Instant`. The ViewModel adds text and time zone. When you change a test drive, its own booking does not count.

## Components

| Component | Responsibility |
| --- | --- |
| `AppDatabase` | Three tables, three DAOs, two converters |
| `StringListColumnConverter` | Stores the image paths of a car as JSON |
| `SeedDatabase`, `Seed` | Fill a new database in the correct order |
| `PersonRepository`, `CarRepository`, `TDriveRepository` | Load and write single entities |
| `PersonReadModel`, `CarReadModel`, `TDriveReadModel` | Provide values for lists and selections |
| `TDriveUcSave` | Checks the distance and stores the test drive |
| `PersonViewModel`, `CarViewModel`, `TDriveViewModel` | Control the three editors |
| `PeopleViewModel`, `CarsViewModel`, `TDrivesViewModel` | Observe the three lists and delete |
| `SelectionField` | Selection with search for seller, driver and car |
| `AppNavigation` | Connects tabs, ViewModels and Snackbar |

## Lists

All three lists work like the [list in A5_01](../A5_01_PeopleRoom3/readme501.md#list). The screen shows the loading indicator, the load failure and Retry. Swiping right opens the editor. Tapping a card opens nothing. Swiping left asks before deleting. The list leaves space at the bottom, so the FAB does not cover the last row.

A person with cars or test drives and a car with test drives cannot be deleted. Room rejects the delete, and the list shows a message.

## Editors

Mode, `allows()`, Save and Cancel work as in [A5_01](../A5_01_PeopleRoom3/readme501.md#editor). Each editor has its own mode, though: `PersonEditorMode`, `CarEditorMode` and `TDriveEditorMode`. This way `LoadFailed` always carries the matching failure type. This is also new:

| Editor | New compared with A5_01 |
| --- | --- |
| Person | Button for the cars on offer with a bottom sheet |
| Car | Selection of the seller, up to eight images |
| Test drive | Selection of driver and car, start time, use case when saving |

Save is disabled while a required text field is empty. These are first and last name, manufacturer and model, and the start time. The validator reports seller, image, driver and car when saving.

**Selections:** They load independently of the form. Each has its own progress, its own failure and its own Retry. The mode therefore always allows `RetryPeople` and `RetryCars`. The ViewModel checks whether there is a load failure.

**Several images:** The first image is the main image. The import copies the images one after the other. If one fails, the others remain and one message appears. If only one place is left, the app opens the picker for a single image.

**Start time:** Room stores an `Instant`. The form shows local time as text. The mapping converts between them.

## Navigation

Every tab has its own back stack.

| Learning objective | Example |
| --- | --- |
| **Multiple back stacks** | Scroll the list of people, switch to the cars and back: the list is at the same position |
| **Nested navigation** | Change a person, open one of their cars, go back: the unsaved input is still there |

A car opened from a person lives in the back stack of the people. Back therefore returns to the person and not to the list of cars.

The bottom navigation appears only on the three lists. You leave an editor with Save, Cancel or Back.

**System Back** first goes back within the selected tab, then to the people. Only from there do you leave the app. While saving, the following happens:

- System Back cannot cancel the running write.
- After saving, the editor closes.
- The success message appears on the previous screen.
- It survives the change because the state of the Snackbar lives above the entries.

## Deliberately accepted limitations

- **A test drive has no duration.** The app only checks the distance between two start times. A person can book two different cars at the same time.
- **The message names only the next free time afterwards.** An earlier time may also be free.
- **Image files remain,** for example after Cancel or after a car has been deleted.
- **Unsaved input is lost** if Android stops the process. The back stacks are restored, the forms are not.
- **There is no migration.** After a change of the schema, the app must be reinstalled.
- **Artificial delays** make loading and saving visible. `AppTiming` defines them, and unit tests set them to zero.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Relationships, foreign keys, JOINs, repository, use case, converting form and car, editors for car and test drive |
| `validation` packages | Person editor, name length limit, failures, cancellation, Retry, limit of eight images, lists, sample data, navigation and state restoration |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

`UsedCarsRelationshipTest`, `ForeignKeyTest` and `TDriveUcSaveTest` are a good start. The first two use a real Room database in memory. The third needs neither Android nor Room.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Teaching materials

The teaching materials (in German) explain the topic across projects: [Room 3](../TeachingMaterials/05_Room3/README.md), [Koin](../TeachingMaterials/00_Grundlagen/Koin_ger.md), and [Testing](../TeachingMaterials/00_Grundlagen/Testing_ger.md).

## Learning path

1. Draw the three tables with their keys. Where is the foreign key, and why there?
2. Compare `findByIdWithCars()` and `findWithTestDriveCars()`. Which question does each query answer?
3. Replace the LEFT JOIN in `observeAllWithSeller()` with a JOIN. When do you see a difference?
4. Delete a person with cars. Trace the error from Room to the Snackbar.
5. Book the same car twice, ten minutes apart. Where does the time in the message come from?
6. Explain why the test drive has a use case and the car has none.
7. Change a person, open one of their cars and go back. Why is the input still there?
8. Scroll two lists and switch tabs. What is preserved, and where does this state live?
9. Read `ForeignKeyTest`. Which rules of the table above does it check?
