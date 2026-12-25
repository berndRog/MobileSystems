# A2_02_Layout

[English](readme202.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt zeigt, wie Compose Inhalte anordnet. Fünf kleine Beispiele behandeln `Column`, `Row`, `Box` und Bilder. Jedes Beispiel steht in einer eigenen Datei. Sie zeigen immer genau eines davon an.

Vorausgesetzt werden Composables und State aus [A2_01_Count](../A2_01_Count/readme201_ger.md).

## Lernziele

- Sie können Elemente mit `Column`, `Row` und `Box` anordnen.
- Sie können feste Größen, Anteile mit `fraction` und `weight` vergleichen.
- Sie können erklären, warum die Reihenfolge der Modifier zählt.
- Sie können ein Bild als Hintergrund hinter den Inhalt legen.
- Sie können `ContentScale.Crop` und `ContentScale.Fit` unterscheiden.

## Beispiele

| `EXAMPLE` | Composable | Schwerpunkt |
| --- | --- | --- |
| 1 | `ExampleColumn` | Drei Boxen untereinander. Die mittlere füllt mit `weight` die restliche Höhe |
| 2 | `ExampleRow` | Drei Rows mit festen Breiten, `fraction` und `weight` |
| 3 | `ExampleBox` | Ein Bild mit einem Button darauf. `align` setzt den Button in die Ecke |
| 4 | `ExampleImage` | Zwei quadratische Bilder mit `Crop` und `Fit` nebeneinander |
| 5 | `ExampleBackgroundImage` | Ein Bild als Hintergrund, darüber ein durchsichtiger `Scaffold` |

Die Bilder liegen in `res/drawable`.

## Ein Beispiel auswählen

`MainActivity` wählt das Beispiel über die Konstante `EXAMPLE` im `companion object` (Tabelle oben). Voreingestellt ist `EXAMPLE = 5`.

Die Activity legt einen `Scaffold` an. Sein `innerPadding` hält den Inhalt frei von Statusleiste und Navigationsleiste. Dazu kommt ein Rand von 16 dp links und rechts. `ExampleColumn` setzt selbst `fillMaxHeight`. Erst mit einer begrenzten Höhe kann `weight` den Rest verteilen. `ExampleBackgroundImage` bringt einen eigenen, durchsichtigen `Scaffold` mit und erhält keinen Modifier.

## Größen in Column und Row

| Modifier | Wirkung |
| --- | --- |
| `size`, `width`, `height` | Feste Größe in dp |
| `fillMaxWidth(0.9f)` | 90 Prozent der verfügbaren Breite |
| `weight(1f)` | Anteil am Platz, der nach den festen Größen übrig bleibt |
| `fillMaxHeight(0.25f)` in einer Row | 25 Prozent der Höhe, die die Row höchstens zulässt, nicht der Höhe der Nachbarn |

## Tests

| Test | Inhalt |
| --- | --- |
| `ExampleColumnTest` (Gerät) | Überschrift sichtbar, die drei Boxen stehen in der richtigen Reihenfolge untereinander |

Lokale JVM-Tests gibt es in diesem Projekt nicht.

```bash
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Wählen Sie `EXAMPLE = 1`. Entfernen Sie in `ExampleColumn` `fillMaxHeight`. Was passiert mit der grünen Box?
2. Wählen Sie `EXAMPLE = 2`. Warum ist die blaue Box in der zweiten Row so hoch?
3. Ergänzen Sie bei einer Box `.padding(8.dp)` einmal vor und einmal nach `background`. Was ändert sich?
4. Wählen Sie `EXAMPLE = 4`. Ersetzen Sie `Fit` durch `FillBounds`. Was passiert mit der Kuh?
5. Wählen Sie `EXAMPLE = 5`. Setzen Sie `alpha` auf `0.5f`. Was ändert sich am Bild und am Text?

## Weiter mit A2_03

[A2_03_TextField](../A2_03_TextField/readme203_ger.md) baut ein Formular mit Textfeldern und vergleicht drei Orte für den Zustand.
