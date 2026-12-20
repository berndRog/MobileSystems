# PeopleData

English | [Deutsch](readme_ger.md)

## Purpose

`PeopleData` is the Android library with the Room data layer for people in chapters 2 to 4. It is used by A2_04, A3_01 to A3_05 and A4_01.

| Lives in PeopleData | Stays in the app |
| --- | --- |
| Table `Person` (`PersonDto`), `IPersonDao`, `AppDatabasePerson` | Domain: `Person`, `IPersonRepository` |
| Koin module `databaseModulePerson` | `PersonRepository` and the mapping between `Person` and `PersonDto` |
| Sample data: `Seed`, `SeedDatabase` and 26 sample images | UI, ViewModels, Koin module of the app |

The repository stays in the app on purpose. There you can produce errors deliberately and watch how the UI reacts.

The apps from chapter 5 on (A5_01 and later) do not use PeopleData. They build their own data layer.

## Integration

Open an **app directory** in Android Studio. PeopleData has no launcher and no Gradle settings of its own. The app includes it next to Shared:

~~~kotlin
// settings.gradle.kts
include(":PeopleData")
project(":PeopleData").projectDir = file("../PeopleData")

// build.gradle.kts
implementation(project(":Shared"))
implementation(project(":PeopleData"))
~~~

The library uses the convention plugin `mobile.android.library` from [build-logic](../build-logic/) and sets its own namespace `de.rogallab.mobile.peopledata` in [build.gradle.kts](build.gradle.kts). It depends on [Shared](../Shared/readme.md) for the `Instant` converter, logging, input sanitizing and the private image storage.

## Contents

Paths refer to `src/main/java/de/rogallab/mobile/peopledata/`.

| Part | Path | Task |
| --- | --- | --- |
| `PersonDto` | `data/local/dtos` | Row of the table `Person`. Primary key is a UUID string. |
| `IPersonDao` | `data/local` | `observeAll()` as `Flow`, sorted by first name. `findById`, `count`, `insert` (aborts on conflict), `update`, `delete`. |
| `AppDatabasePerson` | `data/local/database` | Room database, version 1, with `InstantIsoStringConverters` from Shared. |
| `databaseModulePerson(databaseName, ioDispatcher)` | `di` | Registers the database and the DAO as singletons. Uses `BundledSQLiteDriver`. The dispatcher defaults to `Dispatchers.IO`. |
| `Seed` | `data/local` | Creates the 26 sample people as `PersonDto`. |
| `SeedDatabase` | `data/local` | Fills an empty table at app start. |
| Sample images | `src/main/res/drawable` | `man_01` … `man_13`, `woman_01` … `woman_13` |

## Sample data

All apps get the same 26 people with fixed IDs (`01000000-0000-…` to `26000000-0000-…`). There are two levels:

~~~kotlin
seedDatabase.seedPeople(withDetails = false)  // A2_04: names only
seedDatabase.seedPeople(withDetails = true)   // from A3_01: e-mail, phone, image
~~~

With `withDetails = true`, `Seed` copies the images into the private image directory of the app. For this it needs `IImageFileStorage` from Shared, so the app also loads `imageStorageModule`. `Random(0)` produces the same phone numbers on every start.

Wiring in A3_01:

~~~kotlin
// appModule()
single<Seed> { Seed(imageFileStorage = get<IImageFileStorage>()) }
single<SeedDatabase> {
   SeedDatabase(
      personDao = get<IPersonDao>(),
      database = get<AppDatabasePerson>(),
      seed = get<Seed>(),
   )
}

// MainApplication.onCreate()
modules(databaseModulePerson(Globals.databaseName))
modules(imageStorageModule(directoryName = Globals.imageDirectoryName))
// …
appScope.launch { seedDatabase.seedPeople(withDetails = true) }
~~~

A2_04 creates `Seed()` without image storage.

Behaviour of `SeedDatabase`:

- Seeding runs on every start. Only an empty table is filled. Otherwise `seedPeople` returns `false`.
- If you delete all people, the next start fills the table again.
- Each person is a separate insert. If the app ends during seeding, the list stays incomplete. The next start does not complete it, because the table is no longer empty.
- A `CancellationException` is rethrown. Other exceptions are logged and reported as `false`.

## Known limitations

- **An update without a match goes unnoticed.** `update` and `delete` do not report how many rows they changed.
- **No schema export.** `exportSchema = false`, version 1. There are no migrations yet.

## Tests

| Test | Kind | Content |
| --- | --- | --- |
| `PersonDtoTest` | local | Defaults, a new UUID per instance, constructor values (3 tests) |
| `PersonDaoInstrumentedTest` | instrumented | Insert, find, update, delete, conflict on duplicate key, sort order (6 tests) |
| `DatabaseModuleInstrumentedTest` | instrumented | Koin delivers database and DAO as singletons (1 test) |

Start the tests through an app that includes PeopleData, for example from the repository root:

~~~bash
./gradlew -p A3_01_Material :PeopleData:testDebugUnitTest
ANDROID_SERIAL=emulator-5554 ./gradlew -p A3_01_Material :PeopleData:connectedDebugAndroidTest
~~~
