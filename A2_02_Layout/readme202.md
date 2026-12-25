# A2_02_Layout

English | [Deutsch](readme202_ger.md)

## Purpose and prerequisites

This project shows how Compose arranges content. Five small examples cover `Column`, `Row`, `Box` and images. Each example lives in its own file. You always show exactly one of them.

Prerequisites are composables and state from [A2_01_Count](../A2_01_Count/readme201.md).

## Learning objectives

- You can arrange elements with `Column`, `Row` and `Box`.
- You can compare fixed sizes, fractions and `weight`.
- You can explain why the order of modifiers matters.
- You can place an image as a background behind the content.
- You can distinguish `ContentScale.Crop` from `ContentScale.Fit`.

## Examples

| `EXAMPLE` | Composable | Focus |
| --- | --- | --- |
| 1 | `ExampleColumn` | Three boxes below each other. The middle one fills the remaining height with `weight` |
| 2 | `ExampleRow` | Three rows with fixed widths, `fraction` and `weight` |
| 3 | `ExampleBox` | An image with a button on top. `align` puts the button in the corner |
| 4 | `ExampleImage` | Two square images side by side with `Crop` and `Fit` |
| 5 | `ExampleBackgroundImage` | An image as background with a transparent `Scaffold` on top |

The images are in `res/drawable`.

## Choosing an example

`MainActivity` chooses the example with the constant `EXAMPLE` in the `companion object` (table above). The default is `EXAMPLE = 5`.

The activity creates a `Scaffold`. Its `innerPadding` keeps the content clear of the status bar and the navigation bar. A margin of 16 dp is added left and right. `ExampleColumn` sets `fillMaxHeight` itself. Only with a bounded height can `weight` distribute the rest. `ExampleBackgroundImage` brings its own transparent `Scaffold` and gets no modifier.

## Sizes in Column and Row

| Modifier | Effect |
| --- | --- |
| `size`, `width`, `height` | Fixed size in dp |
| `fillMaxWidth(0.9f)` | 90 percent of the available width |
| `weight(1f)` | Share of the space left after the fixed sizes |
| `fillMaxHeight(0.25f)` in a row | 25 percent of the height the row allows at most, not of the neighbors' height |

## Tests

| Test | Content |
| --- | --- |
| `ExampleColumnTest` (device) | Heading visible, the three boxes are stacked in the right order |

This project has no local JVM tests.

```bash
./gradlew connectedDebugAndroidTest
```

## Learning path

1. Choose `EXAMPLE = 1`. Remove `fillMaxHeight` in `ExampleColumn`. What happens to the green box?
2. Choose `EXAMPLE = 2`. Why is the blue box in the second row so tall?
3. Add `.padding(8.dp)` to a box once before and once after `background`. What changes?
4. Choose `EXAMPLE = 4`. Replace `Fit` with `FillBounds`. What happens to the cow?
5. Choose `EXAMPLE = 5`. Set `alpha` to `0.5f`. What changes in the image and the text?

## Continue with A2_03

[A2_03_TextField](../A2_03_TextField/readme203.md) builds a form with text fields and compares three places for the state.
