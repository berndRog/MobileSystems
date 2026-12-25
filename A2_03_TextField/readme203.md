# A2_03_TextField

English | [Deutsch](readme203_ger.md)

## Purpose and prerequisites

This project shows a form with first and last name. It teaches how a `TextField` works together with state. Three variants hold the form in different places: in the composable, in a ViewModel following MVVM, and in a ViewModel following MVI. All three show the same `PersonScreen`.

Prerequisites are state, state hoisting and `StateFlow` from [A2_01_Count](../A2_01_Count/readme201.md) and layouts from [A2_02_Layout](../A2_02_Layout/readme202.md).

## Learning objectives

- You can control a `TextField` through `value` and `onValueChange`.
- You can write a reusable, stateless input field.
- You can hold a form as an immutable object and change it with `copy`.
- You can separate input values and finished data into two models.
- You can model user actions as intents.
- You can distinguish MVVM from MVI by the way the ViewModel is called.

## Three variants

| Variant | Location of the form | Path of the events | After a rotation |
| --- | --- | --- | --- |
| `PersonAdapterSth` | In the adapter, `remember` | `copy` directly in the callback | Input is lost |
| `PersonAdapterMvvm` | `PersonViewModelMvvm`, `StateFlow` | One function per event | Input is kept |
| `PersonAdapterMvi` | `PersonViewModelMvi`, `StateFlow` | `onIntent` with a `PersonIntent` | Input is kept |

`MainActivity` chooses the variant with the constant `VERSION` in the `companion object`: 1 = `PersonAdapterSth`, 2 = `PersonAdapterMvvm`, 3 = `PersonAdapterMvi`. The default is `VERSION = 3`. Activate exactly one of the three lines.

## The controlled TextField

A `TextField` does not store its text itself. It shows `value` and reports every input through `onValueChange`. Only the caller takes over the new text. `InputName` passes both on and serves for first and last names. From 21 characters on, the field shows an error.

## Two person models

| Model | Task | Spaces at the edges |
| --- | --- | --- |
| `PersonForm` | Input while typing | Kept |
| `Person` | Finished record with ID | Removed |

`PersonForm.toPerson()` turns the input into a person. While typing, every text stays unchanged. Only then can you enter `Anna Lena`, because `Anna ` is in the field in between.

**Save** puts the trimmed names back into the form. There is no repository yet. **Cancel** clears the form. Save is only enabled when both fields contain more than spaces.

## Components

| Component | Task |
| --- | --- |
| `MainActivity` | Chooses the variant |
| `PersonScreen` | Shows the form, without state |
| `InputName` | Text field for a name |
| `PersonForm`, `PersonUiState` | Hold the input |
| `PersonAdapterSth` | Holds the form itself |
| `PersonViewModelMvvm`, `PersonAdapterMvvm` | MVVM variant |
| `PersonViewModelMvi`, `PersonIntent`, `PersonAdapterMvi` | MVI variant |

## Tests

| Test | Content |
| --- | --- |
| `PersonViewModelsTest` | Both ViewModels: raw values while typing, every intermediate value of double names, trimming on save, cancel. Also `PersonForm.toPerson()` |
| `PersonScreenTest` (device) | Save is enabled only with both names, not with spaces alone. The MVI adapter sends save and cancel |

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Deliberately accepted limitations

- **Nothing is stored.** Save only writes to the log and to the form.

## Learning path

1. Enter both names and clear one field again. When is Save enabled?
2. Choose `VERSION = 1` and rotate the device. What is left of the input?
3. Choose `VERSION = 2` and rotate again. Why is the result different?
4. Follow one letter from `onValueChange` back into the field. Which functions does it pass with MVVM and with MVI?
5. Enter ` Anna Lena ` with spaces at the edges and save. Where do the spaces disappear?
6. Add a new intent for a test. What does the compiler report in the `when` of `onIntent`?

## Continue with A2_04

[A2_04_LazyColumn](../A2_04_LazyColumn/readme204.md) shows a list of people from a Room database.
