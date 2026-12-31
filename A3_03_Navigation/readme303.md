# A3_03_Navigation

English | [Deutsch](readme303_ger.md)

## Purpose and prerequisites

This project connects the list of people and the editor with Navigation 3. A click on a card opens the person, the FAB opens an empty form. Save and Cancel return to the list. It builds on [A3_02_EffectHandling](../A3_02_EffectHandling/readme302.md).

Shared provides ready-made infrastructure: back stack, navigator and display for the navigation, effect transport and `resultOf`.

PeopleData provides the Room database with its DAO and the sample data.

Prerequisites are `LazyColumn`, state hoisting, MVI with UiState and effects, and Snackbar.

## Learning objectives

- You can describe navigation destinations as serializable keys.
- You can assign an adapter to every key with an `entryProvider`.
- You can trace a click from the screen to the change of the back stack.
- You can connect business effects with the technical navigation.
- You can derive the lifetime of a ViewModel from its position.
- You can derive the allowed actions from an `EditorMode`.
- You can distinguish form values from a valid person.

## Components

| Component | Responsibility |
| --- | --- |
| `NavigationKeys` | Describes the destinations `PeopleKey` and `PersonKey` |
| `AppNavigation` | Connects keys, ViewModels, adapters and Snackbar |
| `SingleNavigationState` (Shared) | Holds the back stack |
| `SingleNavigator` (Shared) | Changes the back stack |
| `SingleNavDisplay` (Shared) | Shows the top entry and the animations |
| `PeopleScreen` | Shows progress, error or list and reports clicks through callbacks |
| `PersonCard` | Shows one person with a delete button |
| `PeopleAdapter` | Turns callbacks into intents and forwards effects |
| `PeopleViewModel` | Observes the list, reports navigation and deletes |
| `PersonAdapter`, `PersonScreen` | Show the editor |
| `PersonViewModel` | Controls loading, input, Save and Cancel |
| `PersonForm` | Holds the input, even if unfinished |
| `PersonValidator` | Returns `null` or an error message |
| `PersonRepository` | Observes the list, loads and writes single people |
| `SeedDatabase`, `Seed` (PeopleData) | Fill an empty database at app start |

The images are fixed sample images.

## Keys and back stack

| Key | Destination | Parameters |
| --- | --- | --- |
| `PeopleKey` | List, bottom key | none |
| `PersonKey` | Editor | `personId`: `null` for a new person |

The back stack is a list of keys. The top key decides what is visible.

| Event | Back stack afterwards |
| --- | --- |
| App starts | `[PeopleKey]` |
| Click on a card | `[PeopleKey, PersonKey("…")]` |
| Save or Cancel | `[PeopleKey]` |

`PersonKey` also contains an `entryId`. It distinguishes two visits to the same person. Both keys are serializable, so Android can save and restore the back stack.

## The way to the editor and back

**Forward:** `PersonCard` → `Update(personId)` → `PeopleViewModel` → effect `NavigateTo(personId)` → `PeopleAdapter` → `AppNavigation` → `navigateTo(…)`

**Back:** `PersonViewModel` → effect `Saved` or `Cancelled` → `PersonAdapter` → `AppNavigation` → `navigateBack(…)`

The ViewModel only reports what should happen. It knows neither the back stack nor the navigator. Only `AppNavigation` calls the navigator.

Every call names its sender with `from`. The navigator executes it only if this visit is still active. A double click therefore opens only one editor.

## Lifetime of the ViewModels

| ViewModel | Created in | Lives |
| --- | --- | --- |
| `PeopleViewModel` | `AppNavigation`, above the entries | on during all editor visits |
| `PersonViewModel` | Entry of `PersonKey` | until the entry is removed |

Every visit gets a new `PersonViewModel`, so old input never reappears.

`SnackbarHostState` also lives above the entries. The message "saved" therefore survives the change to the list.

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
| `Loading` | The person is being loaded | Cancel |
| `LoadFailed` | The person is missing or loading failed | Cancel, and Retry for `Failed` |
| `Ready` | The form is ready | All except Retry |
| `Saving` | Room is storing the person | None |

`allows()` checks these rules in one place. The mode changes before the coroutine starts, so a second click on Save has no effect.

**Save:** normalize the form → validate → convert to `Person` → repository → DAO. After a success the ViewModel sends `Saved`. After an error the input is kept.

**Cancel:** The ViewModel sends `Cancelled`. Room stays unchanged. NavDisplay handles System Back with a preview and `PopReason.CANCEL`. Only during `Saving` does the adapter intercept Back and discard it.

The arrow in the TopAppBar saves. After a load failure it cancels.

## Effects and navigation

| Effect | `AppNavigation` |
| --- | --- |
| `NavigateTo(personId)` | Opens the editor, without an id for a new person |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, then a Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowMessage`, `ShowError` | Snackbar |

The transitions run in slow motion on purpose: `Globals.animationDuration` is 5000 ms. This makes the animations and the preview of the Back gesture easy to follow. Later projects use shorter values.

The [navigation slides](../TeachingMaterials/03_Navigation3/Slides_SharedSingleNavigation_ger.md) (in German) explain why the back stack lives in Shared.

## Deliberately accepted limitations

- **Unsaved input is lost** if Android stops the process. The back stack is restored, the form is not.
- **The delete button deletes at once,** without asking.
- **Image files remain** when you delete a person.
- **An update without a match goes unnoticed.** The DAO from PeopleData does not report how many rows it changed.
- **Sample data returns.** If you delete all people, the next start fills the database again.
- **Artificial delays** make loading and saving visible. `AppTiming` defines them, and unit tests set them to zero.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Create and Cancel with the return to the list, list, loading, converting form and person |
| `validation` packages | Normalizing the input, failures while loading, saving and deleting, cancellation, retry, System Back, predictive Back, late callbacks of old visits, state restoration |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

`NavigationCourseTest` checks Create and Cancel in the whole app. Shared tests the technical part of back stack and navigator.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Open a person and go back. Follow the back stack in Logcat.
2. Trace a click from `PersonCard` to `navigateTo`. Who knows the back stack, and who does not?
3. Compare the FAB and a click on a card. How do the two values of `PersonKey` differ?
4. Compare Save, Cancel and System Back. What triggers the return in each case, and which `PopReason` belongs to it?
5. Start the Back gesture in the editor slowly and cancel it. What does the preview show, and does the back stack change?
6. Open the same person twice in a row. What is the `entryId` for?
7. Imagine `koinViewModel<PeopleViewModel>()` inside the entry. What would change?
8. Make a Save fail. Why does the editor stay open?
9. Enter `Anna Lena`. When does the `PersonForm` become a `Person`?
10. Read `NavigationCourseTest`. Which steps of a user does the test reproduce?

## Continue with A3_04

[A3_04_SwipeGestures](../A3_04_SwipeGestures/readme304.md) replaces the click on the card and the delete button with swipe gestures. There, the app asks before it deletes.
