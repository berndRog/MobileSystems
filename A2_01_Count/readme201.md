# A2_01_Count

English | [Deutsch](readme201_ger.md)

## Purpose and prerequisites

The first project of the course shows a counter with a button. A click increases the value. It shows how state drives a user interface in Jetpack Compose. Four variants put the state in four different places.

Shared provides `BaseActivity` and logging with `Alog`.

Prerequisites are Kotlin basics, classes and lambdas.

## Learning objectives

- You can show a composable in an activity with `setContent`.
- You can create state with `remember` and `mutableIntStateOf`.
- You can explain when Compose runs a composable again.
- You can distinguish `remember` from `rememberSaveable`.
- You can write a stateless composable and hoist its state.
- You can hold state in a `StateFlow` in a ViewModel.

## Four variants

| Variant | Location of the state | After a rotation |
| --- | --- | --- |
| `CountScreen1` | In the composable, `remember`, access through `.value` | Counter starts at 0 again |
| `CountScreen2` | In the composable, `remember`, access through `by` | Counter starts at 0 again |
| `Stateholder` + `CountScreen3` | In the calling composable, `rememberSaveable` | Counter is kept |
| `CountAdapter` + `CountViewModel` | In the `StateFlow` of a ViewModel | Counter is kept |

`CountScreen3` holds no state. The value arrives as a parameter, and the click goes back as a callback. This pattern is called state hoisting. Stateholder and adapter use the same screen.

## Choosing a variant

`MainActivity` chooses the variant with the constant `VERSION` in the `companion object`. The default is `VERSION = 1`. Activate exactly one of the four lines.

| `VERSION` | Variant |
| --- | --- |
| 1 | `CountScreen1` |
| 2 | `CountScreen2` |
| 3 | `Stateholder` + `CountScreen3` |
| 4 | `CountAdapter` + `CountViewModel` |

## Watching recomposition

Each composable counts its executions in a `SideEffect`. With `isComp = true` the counters appear in Logcat as `Composition #`. They show which composables Compose runs again after a click.

## Components

| Component | Task |
| --- | --- |
| `MainActivity` | Chooses the variant and shows two previews |
| `CountScreen1`, `CountScreen2` | Hold the counter themselves |
| `Stateholder` | Holds the counter for `CountScreen3` |
| `CountScreen3` | Shows the counter without holding it |
| `CountViewModel` | Holds the counter in a `StateFlow` |
| `CountAdapter` | Connects ViewModel and `CountScreen3` |

## Tests

| Test | Content |
| --- | --- |
| `CountViewModelTest` | Two clicks raise the value in the ViewModel to 2 |
| `CountScreenTest` (device) | The button reports the click, the screen shows the new value |

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Start the app with `VERSION = 1` and tap the button several times. Which counters appear in the log?
2. Rotate the device. What happens to the counter? Why?
3. Choose `VERSION = 2`. What does `by` change in the code, and what in the behavior?
4. Choose `VERSION = 3` and rotate the device. Why is the value kept now?
5. Choose `VERSION = 4`. Where does the counter live now, and who may change it?
6. Replace `remember` in `CountScreen1` with a plain variable for a test. What does the screen show after a click?

## Continue with A2_02

[A2_02_Layout](../A2_02_Layout/readme202.md) arranges content with `Column`, `Row` and `Box` and shows images.
