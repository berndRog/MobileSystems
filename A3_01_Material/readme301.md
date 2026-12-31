# A3_01_Material

English | [Deutsch](readme301_ger.md)

## Purpose and prerequisites

This project shows a form and a list with Material 3. It focuses on two topics: the reusable input component `InputValueString` and an app in two languages. Validation and an editor that stores data in Room complete the example. The project builds on [A2_03_TextField](../A2_03_TextField/readme203.md) and [A2_04_LazyColumn](../A2_04_LazyColumn/readme204.md).

Shared provides ready-made building blocks: `InputValueString`, `ImageRenderer` and `resultOf`.

PeopleData provides the Room database with its DAO and the sample data.

Prerequisites are simple layouts, `LazyColumn`, state hoisting, `StateFlow` and intents.

## Learning objectives

- You can build a screen with `Scaffold`, `TopAppBar`, FAB, `Card` and buttons.
- You can develop a reusable component from an `OutlinedTextField`.
- You can provide the texts of an app in German and English.
- You can read colors and text styles from `MaterialTheme`.
- You can validate input at the field and before saving with the same rules.
- You can trace the way from an intent to the new UiState.
- You can distinguish form values from a valid person.

## From OutlinedTextField to InputValueString

The component is developed in steps:

| Step | Addition | Purpose |
| --- | --- | --- |
| 1 | `value`, `onValueChange` | The text comes from outside. The field only reports changes |
| 2 | `label`, `leadingIcon` | The user recognizes the field |
| 3 | `keyboardType`, `imeAction` | The keyboard fits the input |
| 4 | Focus handling | Next moves to the next field, Done ends the input |
| 5 | `validate` | The field shows an error message |

`PersonScreen` uses the component four times:

| Field | Validation | Keyboard | Action |
| --- | --- | --- | --- |
| First name | 2 to 50 characters | `Text` | `Next` |
| Last name | 2 to 50 characters | `Text` | `Next` |
| Email | Optional, valid address | `Email` | `Next` |
| Phone | Optional, 6 to 15 digits | `Phone` | `Done` |

Two kinds of state are involved:

| State | Place | Example |
| --- | --- | --- |
| Input value | `PersonForm` in the ViewModel | `firstName` |
| Presentation | Local in `InputValueString` | Is the error message visible? |

The message appears when the field loses focus or the user presses Next or Done. It disappears while the user types.

## Two languages

| File | Language |
| --- | --- |
| [values/strings.xml](src/main/res/values/strings.xml) | English, also the default |
| [values-de-rDE/strings.xml](src/main/res/values-de-rDE/strings.xml) | German |

Both files contain the same names. Android chooses the file by the language of the device. The code only uses the name:

| Place | Access |
| --- | --- |
| Composable | `stringResource(R.string.firstname)` |
| `PersonValidator` | `context.getString(R.string.error_email)` |
| ViewModel | `_strings.getString(R.string.error_person_load)` through `IStringProvider` |

`InputValueString` receives the finished label. The component does not know the language.

## Theme

`AppTheme` chooses a `ColorScheme`: matching the wallpaper on Android 12 and later, otherwise light or dark. The composables ask for roles such as `surface` or `bodyLarge`, not for fixed values.

## The way of the data

`PersonScreen` → intent → `PersonViewModel` → `PersonUiState` → `PersonAdapter` → `PersonScreen`

The list works the same way. There, Room changes the state: after every write, the Flow sends a new list.

## Components

| Component | Responsibility |
| --- | --- |
| `MainActivity` | Shows editor or list |
| `AppTheme` | Defines colors and text styles |
| `PersonAdapter`, `PersonScreen` | Show the editor |
| `PersonViewModel` | Controls loading, input, Save and Cancel |
| `PeopleAdapter`, `PeopleScreen`, `PersonCard` | Show the list |
| `PeopleViewModel` | Observes the list and deletes |
| `PersonForm` | Holds the input, even if unfinished |
| `PersonValidator` | Returns `null` or an error message |
| `PersonRepository` | Observes the list, loads and writes single people |
| `SeedDatabase`, `Seed` (PeopleData) | Fill an empty database at app start |

The images are fixed sample images.

## Choosing a screen

The app has no navigation yet. You choose the screen in `MainActivity`:

| Setting | Result |
| --- | --- |
| `DETAIL = false` (default) | List |
| `DETAIL = true`, `parametersOf("01000000-…")` | Change an existing person |
| `DETAIL = true`, `parametersOf(null)` instead of the ID | Create a new person |

`DETAIL` is in the `companion object` of `MainActivity`.

A click on a card and the FAB therefore have no effect yet. This changes in A3_03.

## Three person models

| Model | Place | Responsibility | Email and phone |
| --- | --- | --- | --- |
| `PersonForm` | Editor | Input while typing | `String`, empty instead of `null` |
| `Person` | Domain, also in the list | Validated record | `String?`, `null` means: not given |
| `PersonDto` (PeopleData) | Room | Row of the table | `String?` |

Loading turns a `Person` into a `PersonForm`. Save goes the other way.

## Editor

| Mode | Meaning | Allowed actions |
| --- | --- | --- |
| `Loading` | The person is being loaded | None |
| `LoadFailed` | The person is missing or loading failed | Retry, Cancel |
| `Ready` | The form is ready | All except Retry |
| `Saving` | Room is storing the person | None |

`allows()` checks these rules in one place. In `LoadFailed`, the screen only shows the Retry button. The mode changes before the coroutine starts, so a second click on Save has no effect.

**Save** runs in four steps:

| Step | Function | Example |
| --- | --- | --- |
| Normalize | `normalized()` | `" Anna Lena "` becomes `"Anna Lena"` |
| Validate | `validatePerson()` | The email `abc` is invalid |
| Convert | `toPerson()` | An empty phone number becomes `null` |
| Write | `create()` or `update()` | Room stores the person |

While the user types, every text stays unchanged. Otherwise it would be impossible to enter `Anna Lena` or `0511 123`.

The editor stays open after Save:

| Result | Form afterwards |
| --- | --- |
| New person stored | Empty, with a new id for the next person |
| Existing person stored | The stored values |
| Invalid input or failed write | The normalized input |

A new form has a new ID. `PersonScreen` ties two things to it. `key(form.id)` creates the input fields again, so their local state (had focus, message visible) starts from scratch. `LaunchedEffect(form.id)` removes the focus and closes the keyboard. Without both, the cursor would stay in the last field after Save, and the empty first name would show "First name is too short." The ViewModel cannot prevent this, because focus and the visibility of the message are UI state.

**Cancel** discards the input without writing to Room. For a new person, it opens an empty form with a new id. For an existing person, it reloads the stored data.

The arrow in the TopAppBar also saves.

## Deliberately accepted limitations

- **Messages only appear in the log.** The app does not show whether saving or deleting succeeded. This changes in A3_02.
- **Save can be rejected silently.** If the invalid field still has the focus, its message is not visible yet.
- **There is no navigation yet.** List and editor are not connected.
- **The delete button deletes at once,** without asking.
- **Image files remain** when you delete a person.
- **Sample data returns.** If you delete all people, the next start fills the database again.
- **Artificial delays** make loading and saving visible. `AppTiming` defines them, and unit tests set them to zero.

## Tests

| Area | Content |
| --- | --- |
| Course tests | Converting form and person, validation, typing double names, Save, loading |
| Device test | Creating, invalid email, Cancel, deleting in the list, no focus and no message after saving a new person |
| `validation` packages | Normalizing the input, two new people in a row, failures while loading and saving, Retry, blocked actions, list, repository |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

`PersonViewModelTest` checks the ViewModel without a UI. `MaterialCourseTest` operates the user interface on the device.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Enter `A` as the first name and press Next. When does the message appear, and when does it disappear?
2. Compare the four uses of `InputValueString` in `PersonScreen`. How do they differ?
3. Develop `InputValueString` from an `OutlinedTextField` yourself. Follow the five steps above.
4. Switch the device to German. Trace one label and one error message to both files.
5. Turn on dark mode. Which colors change without a change in the code?
6. Enter ` Anna Lena ` with spaces at the edges and save. Which step of Save removes them?
7. Enter the email `abc` and save. Why is an enabled Save button not enough as a check?
8. Open an existing person, change the name and press Cancel. Where does the old name come from?
9. Show the list and delete a person. Trace the click from `PersonCard` to the new list.
10. Remove `key(form.id)` in `PersonScreen` for a test. Create a person and save while the cursor is in the last name. What does the first name field show?

## Continue with A3_02

[A3_02_EffectHandling](../A3_02_EffectHandling/readme302.md) shows success and failure as a Snackbar. For this, the ViewModel gets a second output: effects.
