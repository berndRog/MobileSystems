# A2_01_Count

[English](readme201.md) | Deutsch

## Ziel und Voraussetzungen

Das erste Projekt des Kurses zeigt einen Zähler mit einem Button. Ein Klick erhöht den Wert. Daran sehen Sie, wie Zustand eine Oberfläche in Jetpack Compose steuert. Vier Varianten legen den Zustand an vier verschiedene Orte.

Shared stellt `BaseActivity` und das Logging mit `Alog` bereit.

Vorausgesetzt werden Kotlin-Grundlagen, Klassen und Lambdas.

## Lernziele

- Sie können ein Composable mit `setContent` in einer Activity anzeigen.
- Sie können einen State mit `remember` und `mutableIntStateOf` anlegen.
- Sie können erklären, wann Compose ein Composable erneut ausführt.
- Sie können `remember` und `rememberSaveable` unterscheiden.
- Sie können ein Composable zustandslos schreiben und den Zustand anheben.
- Sie können einen Zustand mit `StateFlow` im ViewModel halten.

## Vier Varianten

| Variante | Ort des Zustands | Nach einer Drehung |
| --- | --- | --- |
| `CountScreen1` | Im Composable, `remember`, Zugriff über `.value` | Zähler beginnt wieder bei 0 |
| `CountScreen2` | Im Composable, `remember`, Zugriff über `by` | Zähler beginnt wieder bei 0 |
| `Stateholder` + `CountScreen3` | Im aufrufenden Composable, `rememberSaveable` | Zähler bleibt erhalten |
| `CountAdapter` + `CountViewModel` | Im `StateFlow` eines ViewModels | Zähler bleibt erhalten |

`CountScreen3` hält keinen Zustand. Der Wert kommt als Parameter, der Klick geht als Callback zurück. Dieses Muster heißt State Hoisting. Stateholder und Adapter nutzen denselben Screen.

## Eine Variante auswählen

`MainActivity` wählt die Variante über die Konstante `VERSION` im `companion object`. Voreingestellt ist `VERSION = 1`. Aktivieren Sie genau eine der vier Zeilen.

| `VERSION` | Variante |
| --- | --- |
| 1 | `CountScreen1` |
| 2 | `CountScreen2` |
| 3 | `Stateholder` + `CountScreen3` |
| 4 | `CountAdapter` + `CountViewModel` |

## Recomposition beobachten

Jedes Composable zählt seine Ausführungen in einem `SideEffect`. Mit `isComp = true` erscheinen die Zähler in Logcat unter `Composition #`. So sehen Sie, welche Composables Compose nach einem Klick erneut ausführt.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `MainActivity` | Wählt die Variante und zeigt zwei Previews |
| `CountScreen1`, `CountScreen2` | Halten den Zähler selbst |
| `Stateholder` | Hält den Zähler für `CountScreen3` |
| `CountScreen3` | Zeigt den Zähler, ohne ihn zu halten |
| `CountViewModel` | Hält den Zähler in einem `StateFlow` |
| `CountAdapter` | Verbindet ViewModel und `CountScreen3` |

## Tests

| Test | Inhalt |
| --- | --- |
| `CountViewModelTest` | Zwei Klicks erhöhen den Wert im ViewModel auf 2 |
| `CountScreenTest` (Gerät) | Der Button meldet den Klick, der Screen zeigt den neuen Wert |

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Starten Sie die App mit `VERSION = 1` und tippen Sie mehrmals auf den Button. Welche Zähler erscheinen im Log?
2. Drehen Sie das Gerät. Was passiert mit dem Zähler? Warum?
3. Wählen Sie `VERSION = 2`. Was ändert `by` am Code, was am Verhalten?
4. Wählen Sie `VERSION = 3` und drehen Sie das Gerät. Warum bleibt der Wert jetzt erhalten?
5. Wählen Sie `VERSION = 4`. Wo liegt der Zähler jetzt, und wer darf ihn ändern?
6. Ersetzen Sie in `CountScreen1` `remember` testweise durch eine einfache Variable. Was zeigt der Screen nach einem Klick?

## Weiter mit A2_02

[A2_02_Layout](../A2_02_Layout/readme202_ger.md) ordnet Inhalte mit `Column`, `Row` und `Box` an und zeigt Bilder.
