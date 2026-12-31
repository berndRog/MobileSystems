# A2_04_LazyColumn

English | [Deutsch](readme204_ger.md)

## Purpose and prerequisites

This project shows a list of people in a `LazyColumn`. The people come from a Room database. A ViewModel observes them through a repository. When you delete a person, Room reports the new list and the screen follows by itself. A simple editor creates new people. Koin connects the classes.

PeopleData provides the Room database with its DAO and the sample data.

Shared provides `BaseActivity`, `Alog`, `newUuid` and `resultOf`.

Prerequisites are state hoisting, `StateFlow` and intents from [A2_03_TextField](../A2_03_TextField/readme203.md).

## Learning objectives

- You can show a list with `LazyColumn` and `items`.
- You can explain what a stable `key` is for.
- You can connect a flow from Room with a UiState.
- You can explain why the list is correct by itself after a delete.
- You can describe the task of a repository.
- You can connect classes through their constructors with Koin.

## The way of the data

`Room` → `PersonRepository.observeAll()` → `PeopleViewModel` → `PeopleUiState` → `PeopleAdapter` → `PeopleScreen`

A click on the icon of a card goes the other way: `PersonCard` → `PeopleIntent.Remove` → `PeopleViewModel` → `PersonRepository.remove()` → Room. The card only reports the ID of the person. The ViewModel checks that the person is still in the list, and the repository removes it by ID. Afterwards Room sends the new list. The ViewModel therefore does not change the UiState itself when deleting.

## LazyColumn and key

A `LazyColumn` creates only the visible elements. `PeopleScreen` uses `items` to create a `PersonCard` for each person. The `key` is the ID of the person. Each card stays bound to its person, even when positions change.

`TestLazyColumn` compares three ways to add elements:

| Call | Assignment |
| --- | --- |
| `item { … }` | Exactly one element |
| `items(count = …)` | By position |
| `items(items = …, key = …)` | By ID |

## Three views

`MainActivity` chooses the view with the constant `VERSION` in the `companion object`. The default is `VERSION = 3`.

| `VERSION` | View | Content |
| --- | --- | --- |
| 1 | `TestLazyColumn` | Playground with fixed data |
| 2 | `PersonAdapter` + `PersonScreen` | Editor for first and last name. Save creates the person through the repository |
| 3 | `PeopleAdapter` + `PeopleScreen` | List from Room with delete |

Each view creates its own `Scaffold`. The activity only chooses. The editor works like the MVI variant from A2_03, here with `PersonViewModel`, `PersonIntent` and `PersonUiState` in `create_update`.

## Starting the app

`MainApplication` starts Koin with `appModule` and `databaseModulePerson` from PeopleData. Then `SeedDatabase` fills an empty database with names in the background. On the first start the list is therefore empty for a moment.

## Two person models

| Model | Location | Task |
| --- | --- | --- |
| `Person` | Domain | First name, last name, ID |
| `PersonDto` (PeopleData) | Room | Row of the table, here without email, phone and image |

`mappings.kt` converts between them. ViewModel and screen know only `Person`.

## Components

| Component | Task |
| --- | --- |
| `MainApplication` | Starts Koin and the sample data |
| `appModule` | Connects the repository and both ViewModels |
| `MainActivity` | Gets the ViewModels and chooses the view with `VERSION` |
| `PeopleAdapter`, `PeopleScreen`, `PersonCard` | Show the list |
| `PeopleViewModel` | Observes the list and deletes |
| `PersonAdapter`, `PersonScreen`, `InputName` | Show the editor |
| `PersonViewModel` | Holds the form and creates a person |
| `PersonRepository` | Boundary between domain and Room. Returns errors as `Result` |
| `SeedDatabase`, `Seed` (PeopleData) | Fill an empty database at startup |
| `TestLazyColumn` | Playground with fixed data |

## Tests

| Test | Content |
| --- | --- |
| `PersonMappingsTest` | `Person` → `PersonDto` → `Person` keeps ID and names |
| `PeopleScreenTest` (device) | The card shows the name and reports click and delete |
| `KoinSetupTest` | Starts Koin with the modules of `MainApplication` and resolves every ViewModel; a missing definition fails the test |

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Deliberately accepted limitations

- **A click on the card has no effect.** `Update` only appears in the log. Navigation follows in A3_03.
- **Deleting happens at once,** without a question.
- **Errors appear only in the log.**
- **Every save in the editor creates a new person.** The form keeps the names afterwards. A second click creates the same names again.
- **Sample data comes back.** If you delete all people, the next start fills the database again.

## Learning path

1. Start the app and delete a person. Follow the click to the new list.
2. Find the place where the UiState changes after the delete. Why is it not in `remove`?
3. Choose `VERSION = 1`. What do the three sections of `TestLazyColumn` show?
4. Remove the `key` in `PeopleScreen` for a test. What changes in the recomposition log when deleting?
5. Open `appModule`. Where does the DAO that `PersonRepository` receives come from?
6. Choose `VERSION = 2` and create a person. Switch to `VERSION = 3`. Where is the new person in the list?

## Continue with A3_01

[A3_01_Material](../A3_01_Material/readme301.md) builds an editor with Material 3, validation and two languages.
