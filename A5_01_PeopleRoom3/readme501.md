# A5_01_PeopleRoom3

## Purpose and prerequisites

This project stores people locally with Room 3. A list shows all people. An editor creates and updates them. Both screens follow the MVI pattern with unidirectional data flow.

UI, ViewModels and navigation are the same as in [A4_01_ImagePicker](../A4_01_ImagePicker/readme401.md). New are the own data layer with Room and the read model for the list.

All persistence code lives in this project. Shared provides ready-made infrastructure: image storage, pickers, effect transport, `resultOf` and navigation.

Prerequisites are Kotlin data classes and nullability, basic SQL, coroutines and Flow, state hoisting in Compose, and constructor injection with Koin.

## Learning objectives

- You can define an entity, a DAO and a database with Room.
- You can distinguish form, entity, DTO and list item.
- You can trace an action from the intent to the new UiState.
- You can handle a `Result` with `onSuccess` and `onFailure`.
- You can derive the allowed actions from an `EditorMode`.
- You can distinguish lasting state from one-time effects.
- You can separate the stored image path from the lifetime of the file.

## Components

| Component | Responsibility |
| --- | --- |
| `MainApplication` | Starts Koin and opens Room in the background |
| `di/appModules.kt` | Connects database, DAO, repository, read model and ViewModels |
| `di/effectModule.kt` | Gives each ViewModel its own `EffectDelegate` |
| `PersonForm` | Holds the input and the current image path |
| `PersonValidator` | Returns `null` or an error message |
| `Person` | Domain entity |
| `PersonDto` | Row of the `Person` table |
| `PersonListItem` | Values for the list |
| `PersonRepository` | Loads and writes single people |
| `PersonReadModel` | Observes the list as a Flow |
| `PersonViewModel` | Controls loading, input, image import, Save and Cancel |
| `PeopleViewModel` | Observes the list and deletes after confirmation |
| Adapters and screens | Connect ViewModel, Android APIs and rendering |
| `AppNavigation` | Connects navigation, ViewModels and Snackbar |

The ViewModels use the repository and the read model directly. A local write needs only one DAO call, so this project has no use cases. A use case pays off when several business steps belong together, for example an image upload and a save through a REST API.

## Room

| Column | Kotlin type | Meaning |
| --- | --- | --- |
| `id` | `String` | Primary key |
| `firstName`, `lastName` | `String` | Name |
| `email`, `phone` | `String?` | Optional contact data |
| `imagePath` | `String?` | Path to an image file in private storage |

Room generates the implementations of `AppDatabase` and `IPersonDao` at compile time through KSP. Koin configures the database `people51.db` with version 1.

- `observeAll()` returns a Flow. Room emits a new sorted list after every write.
- `insert()` uses `OnConflictStrategy.ABORT`, so a create never overwrites an existing person.
- `update()` and `deleteById()` return the number of affected rows. The repository checks this number.

`SeedDatabase.onCreate()` inserts the sample data. Room calls this function only when it creates the database. A table that is emptied later stays empty. Schema and sample data are created in one transaction. The image files are not part of it.

## Result and cancellation

| Result | Meaning |
| --- | --- |
| `Result.success(person)` | Room found the person |
| `Result.success(null)` | Room does not know this id |
| `Result.failure(…)` | The access failed |

The repository uses `resultOf` to turn expected errors into `Result.failure`. It rethrows a `CancellationException`. The ViewModel handles both cases directly with `onSuccess` and `onFailure`. It needs neither `try` nor `catch`.

## Editor

The `EditorMode` describes what the editor is doing.

| Mode | Meaning | Allowed actions |
| --- | --- | --- |
| `Loading` | The person is being loaded | Cancel |
| `LoadFailed` | The person is missing or loading failed | Cancel, and Retry for `Failed` |
| `Ready` | The form is ready | All except Retry |
| `ImportingImage` | A gallery image is being copied | Text input, Cancel |
| `Saving` | Room is storing the person | None |

`EditorMode` is a `sealed interface`. `LoadFailed` carries the load failure itself, so the UiState has no separate error field. `allows()` checks the rules of the table in one place. The mode changes before the coroutine starts, so a second click on Save has no effect.

**Load:** `load()` reads the person through the repository. The form appears only after a success. `NotFound` and `Failed` stay visible in the mode `LoadFailed`.

**Input:** The form holds raw values. Even `"Anna "` is kept while typing. The fields show hints but do not change the text.

**Save:** normalize the form → validate → build a person as a snapshot → repository → DAO. After a success the ViewModel sends `Saved`. After an error the editor becomes `Ready` again and keeps the form.

**Cancel:** The ViewModel sends `Cancelled`. Room stays unchanged. NavDisplay handles System Back with a preview and `PopReason.CANCEL`. Only during `Saving` does the adapter intercept Back and discard it.

After `Saved` or `Cancelled` the ViewModel accepts no more intents. This matters because the entry stays alive until the exit animation ends.

## Images

Room stores only the image path. The file lives in the private directory of the app.

| Action | Effect on the form | Effect on files |
| --- | --- | --- |
| Gallery | New path after copying | A new file is created |
| Camera | New path after the capture | The picker has already created the file |
| Remove image | Path becomes `null` | The file remains |
| Save | Room takes the current path | No change |
| Cancel | Room keeps the old path | No change |

## List

The Flow from Room reaches the `PeopleViewModel` through the read model. After a write the list shows the change without another call. A read error ends the Flow. Retry cancels the old observation and starts a new one. The `PeopleScreen` shows the loading indicator, the load failure and Retry.

**Open:** swipe right → `Update` → effect `NavigateTo` → editor. Tapping a card opens nothing.

**Delete:** swipe left → `RequestRemove` → effect `ConfirmRemove` → Snackbar with action → intent `ConfirmRemove` → `_repository.remove(id)`. If the Snackbar disappears without the action, the person remains. The row disappears only when Room emits the new list.

## Effects and navigation

| Editor effect | `AppNavigation` |
| --- | --- |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, then a Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowError(message)` | Snackbar while the visit is active |

`Saved` and `Cancelled` describe how the editor ended. `PopReason` belongs to Shared and only selects the animation. `AppNavigation` translates between them.

`NavigationKeys.kt` contains the destinations `PeopleKey` and `PersonKey`. Every visit of a `PersonKey` has its own `entryId`, so an old callback cannot close a new visit. State, navigator and display come from Shared.

Each adapter owns its Scaffold with TopAppBar and SnackbarHost. Only the active entry shows a SnackbarHost. The shared state lives in `AppNavigation`, so a message survives the change between editor and list.

The [navigation teaching materials](../TeachingMaterials/03_Navigation3/README.md) (in German) explain more.

## Deliberately accepted limitations

This is a teaching project. It avoids extra code for rare cases with harmless consequences.

- **Image files remain.** This applies after Cancel, after replacing or removing an image, and after deleting a person. A real app must remove the photos of deleted people.
- **A camera result can be lost.** If Android stops the app during a capture, the editor reloads the person afterwards. It drops a result that arrives during `Loading` without a message.
- **Unsaved input is lost** if Android stops the process. The back stack is restored, the form is not.
- **A closing editor** may still change its UiState for a moment. It writes nothing and sends no message.
- **Artificial delays** make loading and saving visible. `AppTiming` defines them, and unit tests set them to zero.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Mapping, validation, DAO, repository, ViewModel, Compose, image import and navigation |
| `validation` packages | Error cases, cancellation, seed, delete confirmation, System Back and state restoration |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

Course tests are short and meant to be rebuilt. Validation tests protect the reference solution.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Teaching materials

The teaching materials (in German) explain the topic across projects: [Room 3](../TeachingMaterials/05_Room3/README.md), [Koin](../TeachingMaterials/00_Grundlagen/Koin_ger.md), and [Testing](../TeachingMaterials/00_Grundlagen/Testing_ger.md).

## Learning path

1. Assign `PersonForm`, `Person`, `PersonDto` and `PersonListItem` to their layers.
2. Trace a name change from the text field to the UiState.
3. Trace `load()` with a person, with `null` and with an error.
4. Trace `save()` from the form to the new list.
5. Explain why a second click on Save writes nothing.
6. Change an image and cancel. Check Room and the image directory.
7. Trace a deletion from the swipe to the new list.
8. Explain why an emptied database stays empty after a restart.
