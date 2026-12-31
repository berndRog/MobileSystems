# A3_05_SwipeDeleteUndo

English | [Deutsch](readme305_ger.md)

## Purpose and prerequisites

This project replaces the question before a deletion with Undo. Swiping left hides a person at once. A Snackbar offers Undo. Only when it ends without Undo does the app delete the person. The project is an optional extension of [A3_04_SwipeGestures](../A3_04_SwipeGestures/readme304.md).

Shared provides ready-made infrastructure: `SwipeCard`, `VisualRemovalDelegate`, `ScrollToItemIfNotVisible`, effect transport, `resultOf` and navigation.

PeopleData provides the Room database with its DAO and the sample data.

The prerequisite is the flow from A3_04: gesture, intent, ViewModel, effect and Snackbar. The editor is the same as there.

## Learning objectives

- You can separate hiding from deleting.
- You can place `Remove`, `ShowUndo`, `UndoRemove` and `CommitRemove` in the flow.
- You can explain why Undo needs no write here.
- You can restore the visible state after a failure.
- You can store a one-time request in the UiState and acknowledge it.
- You can compare a question and Undo from the user's point of view.

## Components

| Component | Responsibility |
| --- | --- |
| `SwipeCard` (Shared) | Recognizes the gesture and shows color and icon |
| `VisualRemovalDelegate` (Shared) | Remembers which items are hidden |
| `ScrollToItemIfNotVisible` (Shared) | Scrolls to a row if it is not visible |
| `PeopleScreen` | Shows progress, error or list and reports gestures through callbacks |
| `PersonCard` | Shows one person |
| `PeopleAdapter` | Turns callbacks into intents and forwards effects |
| `PeopleViewModel` | Observes the list, hides and restores people, deletes last |
| `PersonAdapter`, `PersonScreen` | Show the editor |
| `PersonViewModel` | Controls loading, input, Save and Cancel |
| `PersonForm` | Holds the input, even if unfinished |
| `PersonValidator` | Returns `null` or an error message |
| `PersonRepository` | Observes the list, loads and writes single people |
| `SeedDatabase`, `Seed` (PeopleData) | Fill an empty database at app start |
| `AppNavigation` | Connects navigation, ViewModels and Snackbar |

The images are fixed sample images.

## Question and Undo compared

| | A3_04 | A3_05 |
| --- | --- | --- |
| After the swipe | The row stays | The row disappears at once |
| Action of the Snackbar | Deletes the person | Brings the person back |
| End without the action | The person remains | The app deletes the person |
| Intents | `RequestRemove`, `ConfirmRemove` | `Remove`, `UndoRemove`, `CommitRemove` |

Swiping right still opens the editor.

## Deleting with Undo

1. Swiping left sends `Remove`.
2. The ViewModel hides the person and sends the effect `ShowUndo`.
3. `AppNavigation` shows a Snackbar with Undo.
4. The result of the Snackbar decides the next intent:

| Result | Intent | Consequence |
| --- | --- | --- |
| Undo | `UndoRemove` | The person appears again. The repository is not called |
| Snackbar ends without the action | `CommitRemove` | The repository deletes the person |

If the deletion fails, the person appears again together with an error message.

Undo needs no write because the person is still in Room. For the same reason the person keeps the id.

## Two lists

The ViewModel distinguishes two things: the people from Room and the people on the screen. `VisualRemovalDelegate` manages the difference. It remembers the hidden ids.

`visibleItems()` returns the list for the UiState. If Room emits a new list in the meantime, the person still stays hidden.

The delegate knows neither repository nor Compose. It deletes nothing and displays nothing. The ViewModel controls both.

## Scrolling back to the person

After Undo or after a failure, the row may be outside the visible area. The ViewModel then sets `restoredPersonId` in the UiState. `ScrollToItemIfNotVisible` scrolls to this row if necessary. Afterwards the screen reports `RestoreHandled`, and the value becomes `null` again.

This requires stable keys. After a removal, an index may already point to a different person.

## Editor

The editor is the same as in A3_04, which also explains the [three person models](../A3_04_SwipeGestures/readme304.md#three-person-models).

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
| `ShowUndo(…)` | Snackbar with Undo |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, then a Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowMessage`, `ShowError` | Snackbar |

The [navigation slides](../TeachingMaterials/03_Navigation3/Slides_SharedSingleNavigation_ger.md) (in German) explain more.

## Deliberately accepted limitations

- **Unsaved input is lost** if Android stops the process. The back stack is restored, the form is not.
- **After a rotation the Snackbar starts over.** The Snackbar ends with the Activity. The ViewModel keeps the open undos, and `AppNavigation` shows them again. The display time then runs in full once more.
- **Closing the app does not delete either.** While the Snackbar is visible, the person is still in Room.
- **Several Snackbars wait for each other.** If you swipe several people quickly, the messages appear one after the other.
- **Image files remain** when you delete a person.
- **An update without a match goes unnoticed.** The DAO from PeopleData does not report how many rows it changed.
- **Sample data returns.** If you delete all people, the next start fills the database again.
- **Artificial delays** make loading and saving visible. `AppTiming` defines them, and unit tests set them to zero.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Both swipe gestures, list, Undo without a write, loading, converting form and person, navigation |
| `validation` packages | Normalizing the input, failures while loading, saving and deleting, cancellation, retry, System Back, state restoration, deletion after the Snackbar ends, scrolling after Undo, Undo after a rotation |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

`PeopleUndoCourseTest` checks that Undo needs no write. `PeopleUndoValidationTest` checks the deletion after the Snackbar ends and the failure case. `PeopleUndoRecreationTest` checks Undo, deletion and the failure case after a rotation.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Swipe a person to the left. What changes on the screen, and what changes in Room?
2. Choose Undo. Trace `UndoRemove` to the visible list.
3. Swipe again and wait for the Snackbar to end. When does the ViewModel call the repository?
4. Compare `showAction` in `AppNavigation` with A3_04. What is the role of `onDismiss` here?
5. Switch to the editor while the Snackbar is visible. Why does `CommitRemove` still arrive?
6. Rotate the device while the Snackbar is visible. How does `AppNavigation` know that it must appear again?
7. Read `VisualRemovalDelegate`. Why does it need hidden ids and pending items?
8. Read `PeopleUndoCourseTest`. How does the test recognize that there was no write?
9. When is a question better than Undo? Give one example for each.

If time is short, steps 1 to 4 are enough.

## Continue with A4_01

[A4_01_ImagePicker](../A4_01_ImagePicker/readme401.md) adds images from gallery and camera to the editor. There, a question confirms the deletion again.
