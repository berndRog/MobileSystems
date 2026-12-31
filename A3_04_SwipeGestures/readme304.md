# A3_04_SwipeGestures

English | [Deutsch](readme304_ger.md)

## Purpose and prerequisites

This project adds two swipe gestures to the list of people. Swiping right opens a person. Swiping left asks whether the person should be deleted. It builds on [A3_03_Navigation](../A3_03_Navigation/readme303.md).

Shared provides ready-made infrastructure: `SwipeCard`, effect transport, `resultOf` and navigation.

PeopleData provides the Room database with its DAO and the sample data.

Prerequisites are `LazyColumn`, state hoisting, MVI with UiState and effects, and Navigation 3 and Snackbar.

## Learning objectives

- You can add gestures to the rows of a list with `SwipeCard`.
- You can translate a gesture into an intent through a callback.
- You can implement a question before a deletion.
- You can explain why deleting needs two intents.
- You can explain why a `LazyColumn` needs stable keys.
- You can derive the allowed actions from an `EditorMode`.
- You can distinguish form values from a valid person.

## Components

| Component | Responsibility |
| --- | --- |
| `SwipeCard` (Shared) | Recognizes the gesture and shows color and icon |
| `PeopleScreen` | Shows progress, error or list and reports gestures through callbacks |
| `PersonCard` | Shows one person |
| `PeopleAdapter` | Turns callbacks into intents and forwards effects |
| `PeopleViewModel` | Observes the list, asks and deletes |
| `PersonAdapter`, `PersonScreen` | Show the editor |
| `PersonViewModel` | Controls loading, input, Save and Cancel |
| `PersonForm` | Holds the input, even if unfinished |
| `PersonValidator` | Returns `null` or an error message |
| `PersonRepository` | Observes the list, loads and writes single people |
| `SeedDatabase`, `Seed` (PeopleData) | Fill an empty database at app start |
| `AppNavigation` | Connects navigation, ViewModels and Snackbar |

The images are fixed sample images.

## Three person models

| Model | Place | Responsibility | Email and phone |
| --- | --- | --- | --- |
| `PersonForm` | Editor | Input while typing | `String`, empty instead of `null` |
| `Person` | Domain, also in the list | Validated record | `String?`, `null` means: not given |
| `PersonDto` (PeopleData) | Room | Row of the table | `String?` |

Loading turns a `Person` into a `PersonForm`. Save goes the other way. While the user types, every text stays unchanged. Otherwise it would be impossible to enter `Anna Lena` or `0511 123`. Only Save removes spaces at the edges.

## Two gestures

| Gesture | Direction | Intent | Result |
| --- | --- | --- | --- |
| Swipe right | `StartToEnd` | `Update(personId)` | The editor opens |
| Swipe left | `EndToStart` | `RequestRemove(personId)` | A Snackbar asks |

Every gesture takes the same route:

`SwipeCard` → callback in `PeopleScreen` → intent in `PeopleAdapter` → `PeopleViewModel`

Each station knows only its neighbors. `SwipeCard` knows nothing about people. `PeopleScreen` knows nothing about navigation or the database.

## SwipeCard

`SwipeCard` adds the gestures to any content. The caller passes the content as a lambda, here the `PersonCard`.

During the swipe, color and icon show what is going to happen. After the gesture the card snaps back. Only then does it call the callback. The row therefore stays until the person has really been deleted.

## Deleting with a question

1. Swiping left sends `RequestRemove`.
2. The ViewModel sends the effect `ConfirmRemove` with text and id.
3. `AppNavigation` shows a Snackbar with an action.
4. The action sends the intent `ConfirmRemove`.
5. The repository deletes the person.
6. Room emits a new list. `animateItem()` shows the change as a movement.

If the Snackbar disappears without the action, the person remains. The ViewModel never removes the person from the UiState itself. Room remains the single source of truth.

## Editor

| Mode | Meaning | Allowed actions |
| --- | --- | --- |
| `Loading` | The person is being loaded | Cancel |
| `LoadFailed` | The person is missing or loading failed | Cancel, and Retry for `Failed` |
| `Ready` | The form is ready | All except Retry |
| `Saving` | Room is storing the person | None |

`EditorMode` is a `sealed interface`. `LoadFailed` carries the load failure itself, so the UiState has no separate error field. `allows()` checks the rules of the table in one place. The mode changes before the coroutine starts, so a second click on Save has no effect.

**Save:** normalize the form → validate → convert to `Person` → repository → DAO. After a success the ViewModel sends `Saved`. After an error the input is kept.

**Cancel:** The ViewModel sends `Cancelled`. Room stays unchanged. NavDisplay handles System Back with a preview and `PopReason.CANCEL`. Only during `Saving` does the adapter intercept Back and discard it.

The arrow in the TopAppBar saves. After a load failure it cancels.

## Effects and navigation

| Effect | `AppNavigation` |
| --- | --- |
| `NavigateTo(personId)` | Opens the editor, without an id for a new person |
| `ConfirmRemove(…)` | Snackbar with action |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, then a Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowMessage`, `ShowError` | Snackbar |

The [navigation slides](../TeachingMaterials/03_Navigation3/Slides_SharedSingleNavigation_ger.md) (in German) explain more.

## Deliberately accepted limitations

- **Unsaved input is lost** if Android stops the process. The back stack is restored, the form is not.
- **Image files remain** when you delete a person.
- **An update without a match goes unnoticed.** The DAO from PeopleData does not report how many rows it changed.
- **Sample data returns.** If you delete all people, the next start fills the database again.
- **Artificial delays** make loading and saving visible. `AppTiming` defines them, and unit tests set them to zero.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Both swipe gestures, list, deletion, loading, converting form and person, navigation |
| `validation` packages | Normalizing the input, failures while loading, saving and deleting, cancellation, retry, System Back and state restoration |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

`SwipeCourseTest` checks which intent each gesture triggers. Shared tests the technical part of `SwipeCard`.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Swipe in both directions. Watch color, icon and card.
2. Trace swiping right from `SwipeCard` to the open editor.
3. Swipe left and let the Snackbar disappear. What has happened, and what has not?
4. Confirm the deletion. At which point does the row disappear, and who triggers it?
5. Explain why `RequestRemove` and `ConfirmRemove` are two intents.
6. Enter `Anna Lena`. Which values does `PersonForm` contain one after the other, and when is a `Person` created?
7. Use `SwipeCard` with a different card. What do you have to change?
8. Read `SwipeCourseTest` and `PeopleDeleteCourseTest`. Which part of the flow does each one cover?

## Continue with A3_05

[A3_05_SwipeDeleteUndo](../A3_05_SwipeDeleteUndo/readme305.md) deletes without asking and offers Undo afterwards. Compare both ways from the user's point of view.
