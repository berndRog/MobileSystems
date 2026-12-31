# A3_02_EffectHandling

English | [Deutsch](readme302_ger.md)

## Purpose and prerequisites

This project shows how a ViewModel reports one-time events to the UI. "Ada Lovelace was saved" should appear exactly once. Effects exist for this purpose. They complement the UiState from [A3_01_Material](../A3_01_Material/readme301.md).

Shared provides ready-made infrastructure: `EffectDelegate`, `EffectDispatcher`, `EffectHandler`, `SnackbarController` and `resultOf`.

PeopleData provides the Room database with its DAO and the sample data.

Prerequisites are state hoisting, `StateFlow`, intents, and the separation of adapter and screen.

## Learning objectives

- You can choose between UiState and effect.
- You can model effects in a sealed interface.
- You can trace an effect from the ViewModel to the Snackbar.
- You can handle load failures and action failures differently.
- You can distinguish `showError` and `launchShowError`.
- You can derive the allowed actions from an `EditorMode`.
- You can distinguish form values from a valid person.

## UiState or effect?

| Question | UiState | Effect |
| --- | --- | --- |
| How long is the information valid? | Until the state changes | Exactly once |
| What happens after a rotation? | It is shown again | It is not repeated |
| Technique | `StateFlow` | `Channel` as a Flow |
| Examples | Form, list, mode, load failure | "saved", "deletion failed" |

Two kinds of failure are therefore handled differently:

| Failure | Place | Reason |
| --- | --- | --- |
| Loading failed | UiState, with a Retry button | It is valid until a new attempt succeeds |
| Saving or deleting failed | Effect, as a Snackbar | It belongs to a single action |

## The way of an effect

`PersonViewModel` → `EffectDispatcher` → `EffectDelegate` → `EffectHandler` in the `PersonAdapter` → `onMessage` → `SnackbarController` → Snackbar

| Building block (Shared) | Responsibility |
| --- | --- |
| `EffectDispatcher` | Resolves string resources, logs errors, sends the effect |
| `EffectDelegate` | Holds the channel. It keeps effects until the UI collects them |
| `EffectHandler` | Collects the effects in the UI |
| `SnackbarController` | Starts the coroutine for the display |

The ViewModel says what should happen. It knows no Snackbar.

There are two ways to send:

| Function | Use |
| --- | --- |
| `showError`, `showMessage` | In a running coroutine, for example after saving |
| `launchShowError` | In an ordinary function, for example after validating the input |

An effect always goes to only one receiver. Therefore exactly one adapter collects the effects of a ViewModel.

## Interface delegation with by

```kotlin
class PersonViewModel(
   …
   effectDelegate: EffectDelegate<PersonEffect>,
) : ViewModel(), IEffectSource<PersonEffect> by effectDelegate
```

`IEffectSource` requires the property `effects`. With `by`, the delegate provides it. The ViewModel needs no code of its own for this.

## Components

| Component | Responsibility |
| --- | --- |
| `MainActivity` | Shows list or editor and connects the Snackbar |
| `PeopleAdapter`, `PeopleScreen`, `PersonCard` | Show the list |
| `PeopleViewModel` | Observes the list and deletes |
| `PersonAdapter`, `PersonScreen` | Show the editor |
| `PersonViewModel` | Controls loading, input, Save and Cancel |
| `PersonEffect`, `PeopleEffect` | Describe the messages of a feature |
| `PersonForm` | Holds the input, even if unfinished |
| `PersonValidator` | Returns `null` or an error message |
| `PersonRepository` | Observes the list, loads and writes single people |
| `SeedDatabase`, `Seed` (PeopleData) | Fill an empty database at app start |

The images are fixed sample images.

## Choosing a screen

The app has no navigation yet. You choose the screen in `MainActivity`:

| Setting | Result |
| --- | --- |
| `DETAIL = false` | List |
| `DETAIL = true` (default), `parametersOf("01000000-…")` | Change an existing person |
| `DETAIL = true`, `parametersOf(null)` instead of the ID | Create a new person |

`DETAIL` is in the `companion object` of `MainActivity`.

A click on a card and the FAB therefore have no effect yet. This changes in A3_03.

## Three person models

| Model | Place | Responsibility | Email and phone |
| --- | --- | --- | --- |
| `PersonForm` | Editor | Input while typing | `String`, empty instead of `null` |
| `Person` | Domain, also in the list | Validated record | `String?`, `null` means: not given |
| `PersonDto` (PeopleData) | Room | Row of the table | `String?` |

Loading turns a `Person` into a `PersonForm`. Save goes the other way. While the user types, every text stays unchanged. Otherwise it would be impossible to enter `Anna Lena` or `0511 123`. Only Save removes spaces at the edges.

## Editor

| Mode | Meaning | Allowed actions |
| --- | --- | --- |
| `Loading` | The person is being loaded | None |
| `LoadFailed` | The person is missing or loading failed | Retry, Cancel |
| `Ready` | The form is ready | All except Retry |
| `Saving` | Room is storing the person | None |

`allows()` checks these rules in one place. In `LoadFailed`, the screen only shows the Retry button. The mode changes before the coroutine starts, so a second click on Save has no effect.

**Save:** normalize the form → validate → convert to `Person` → repository → DAO. Afterwards the ViewModel sends `ShowMessage` or `ShowError`. The editor stays open:

| Result | Form afterwards |
| --- | --- |
| New person stored | Empty, with a new id for the next person |
| Existing person stored | Unchanged |
| Failure | Unchanged |

A new form has a new ID. `PersonScreen` ties two things to it. `key(form.id)` creates the input fields again, so their local state (had focus, message visible) starts from scratch. `LaunchedEffect(form.id)` removes the focus and closes the keyboard. Without both, the cursor would stay in the last field after Save, and the empty first name would show "First name is too short." The ViewModel cannot prevent this, because focus and the visibility of the message are UI state.

**Cancel** discards the input without writing to Room. For a new person, it opens an empty form with a new id. For an existing person, it reloads the stored data. Cancel is blocked during Loading and Saving.

The arrow in the TopAppBar also saves.

## Deliberately accepted limitations

- **There is no navigation yet.** List and editor are not connected.
- **The delete button deletes at once,** without asking.
- **Image files remain** when you delete a person.
- **Sample data returns.** If you delete all people, the next start fills the database again.
- **Artificial delays** make loading and saving visible. `AppTiming` defines them, and unit tests set them to zero.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Success message, two new people in a row, list, converting form and person, Snackbar on the device, no focus and no message after saving a new person |
| `validation` packages | Normalizing the input, failures while loading, saving and deleting, Retry, blocked actions, cancellation |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

`PersonEffectCourseTest` checks the effects of the ViewModel without a UI. `PersonSnackbarTest` checks the whole way to the visible Snackbar.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Change a person and save. Trace `ShowMessage` from the ViewModel to the Snackbar.
2. Rotate the device after saving. What stays visible, and what does not appear again?
3. Clear the last name and save. Why does the ViewModel use `launchShowError` here?
4. Change the id in `MainActivity` to an unknown value. Why is this failure not an effect?
5. Show the list and delete a person. Which two outputs of the ViewModel do you see?
6. Imagine the success message in the UiState. Which problem arises?
7. Add an effect of your own. Where does the compiler report a missing case?
8. Enter `Anna Lena`. When does the `PersonForm` become a `Person`?
9. Read `PersonEffectCourseTest`. How does the test receive an effect?
10. Why are `key` and `LaunchedEffect` in `PersonScreen` tied to `form.id` and not to `form.firstName`?

## Continue with A3_03

[A3_03_Navigation](../A3_03_Navigation/readme303.md) connects list and editor. The ViewModel also reports the change of the screen as an effect.
