# A2_02_Layout

[English](readme202.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt zeigt, wie Compose Inhalte anordnet. Sechs kleine Beispiele behandeln `Column`, `Row`, `Box`, `FlowRow` und Bilder. Jedes Beispiel steht in einer eigenen Datei. Sie zeigen immer genau eines davon an.

Vorausgesetzt werden Composables und State aus [A2_01_Count](../A2_01_Count/readme201_ger.md).

## Lernziele

- Sie können Elemente mit `Column`, `Row` und `Box` anordnen.
- Sie können feste Größen, Anteile mit `fraction` und `weight` vergleichen.
- Sie können erklären, warum die Reihenfolge der Modifier zählt.
- Sie können Elemente mit `FlowRow` in mehreren Zeilen anordnen.
- Sie können `ContentScale.Crop` und `ContentScale.Fit` unterscheiden.

## Beispiele

| Composable | Schwerpunkt |
| --- | --- |
| `ExampleColumn` | Drei Boxen untereinander. Die mittlere füllt mit `weight` die restliche Höhe |
| `ExampleRow` | Vier Rows mit festen Breiten, `fraction` und `weight` |
| `ExampleBox` | Ein Bild mit einem Button darauf. `align` setzt den Button in die Ecke |
| `ExampleFlowRow` | 20 farbige Boxen, die in neue Zeilen umbrechen |
| `ExampleImage` | Zwei quadratische Bilder mit `Crop` und `Fit` nebeneinander |
| `ExampleBackgroundImage` | Ein Bild als Hintergrund, darüber ein durchsichtiger `Scaffold` |

Die Bilder liegen in `res/drawable`.

## Ein Beispiel auswählen

`MainActivity` zeigt `ExampleColumn`. Kommentieren Sie genau einen anderen Aufruf ein.

Die Activity verwendet keinen `Scaffold`. `safeDrawingPadding` hält den Inhalt frei von Statusleiste und Navigationsleiste. `ExampleColumn` erhält zusätzlich `fillMaxHeight`. Erst mit einer begrenzten Höhe kann `weight` den Rest verteilen. `ExampleBackgroundImage` setzt seine Abstände selbst und erhält keinen Modifier.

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

1. Entfernen Sie in `MainActivity` `fillMaxHeight` bei `ExampleColumn`. Was passiert mit der grünen Box?
2. Aktivieren Sie `ExampleRow`. Warum ist die blaue Box in der zweiten Row so hoch?
3. Ergänzen Sie bei einer Box `.padding(8.dp)` einmal vor und einmal nach `background`. Was ändert sich?
4. Aktivieren Sie `ExampleFlowRow` und drehen Sie das Gerät. Wie verteilen sich die Boxen?
5. Aktivieren Sie `ExampleImage`. Ersetzen Sie `Fit` durch `FillBounds`. Was passiert mit der Kuh?

## Weiter mit A2_03

[A2_03_TextField](../A2_03_TextField/readme203_ger.md) baut ein Formular mit Textfeldern und vergleicht drei Orte für den Zustand.
