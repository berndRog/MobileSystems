# A2_03_TextField

[English](readme203.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt zeigt ein Formular mit Vor- und Nachnamen. Daran lernen Sie, wie ein `TextField` mit Zustand zusammenarbeitet. Drei Varianten halten das Formular an verschiedenen Orten: im Composable, in einem ViewModel nach MVVM und in einem ViewModel nach MVI. Alle drei zeigen denselben `PersonScreen`.

Vorausgesetzt werden State, State Hoisting und `StateFlow` aus [A2_01_Count](../A2_01_Count/readme201_ger.md) sowie Layouts aus [A2_02_Layout](../A2_02_Layout/readme202_ger.md).

## Lernziele

- Sie können ein `TextField` über `value` und `onValueChange` steuern.
- Sie können ein wiederverwendbares Eingabefeld zustandslos schreiben.
- Sie können ein Formular als unveränderliches Objekt halten und mit `copy` ändern.
- Sie können Eingabewerte und fertige Daten in zwei Modellen trennen.
- Sie können Benutzeraktionen als Intents modellieren.
- Sie können MVVM und MVI am Aufruf des ViewModels unterscheiden.

## Drei Varianten

| Variante | Ort des Formulars | Weg der Ereignisse | Nach einer Drehung |
| --- | --- | --- | --- |
| `PersonAdapterSth` | Im Adapter, `remember` | `copy` direkt im Callback | Eingaben gehen verloren |
| `PersonAdapterMvvm` | `PersonViewModelMvvm`, `StateFlow` | Eine Funktion je Ereignis | Eingaben bleiben erhalten |
| `PersonAdapterMvi` | `PersonViewModelMvi`, `StateFlow` | `onIntent` mit einem `PersonIntent` | Eingaben bleiben erhalten |

`MainActivity` wählt die Variante über die Konstante `VERSION` im `companion object`: 1 = `PersonAdapterSth`, 2 = `PersonAdapterMvvm`, 3 = `PersonAdapterMvi`. Voreingestellt ist `VERSION = 3`. Aktivieren Sie genau eine der drei Zeilen.

## Das kontrollierte TextField

Ein `TextField` speichert seinen Text nicht selbst. Es zeigt `value` und meldet jede Eingabe über `onValueChange`. Erst der Aufrufer übernimmt den neuen Text. `InputName` gibt beides weiter und dient für Vor- und Nachnamen. Ab 21 Zeichen zeigt das Feld einen Fehler.

## Zwei Personenmodelle

| Modell | Aufgabe | Leerzeichen am Rand |
| --- | --- | --- |
| `PersonForm` | Eingaben während des Tippens | Bleiben stehen |
| `Person` | Fertiger Datensatz mit ID | Entfernt |

`PersonForm.toPerson()` macht aus den Eingaben eine Person. Beim Tippen bleibt jeder Text unverändert. Nur so lässt sich `Anna Lena` eingeben, denn zwischendurch steht `Anna ` im Feld.

**Speichern** übernimmt die getrimmten Namen in das Formular. Ein Repository gibt es noch nicht. **Abbrechen** leert das Formular. Speichern ist nur aktiv, wenn beide Felder mehr als Leerzeichen enthalten.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `MainActivity` | Wählt die Variante |
| `PersonScreen` | Zeigt das Formular, ohne Zustand |
| `InputName` | Textfeld für einen Namen |
| `PersonForm`, `PersonUiState` | Halten die Eingaben |
| `PersonAdapterSth` | Hält das Formular selbst |
| `PersonViewModelMvvm`, `PersonAdapterMvvm` | MVVM-Variante |
| `PersonViewModelMvi`, `PersonIntent`, `PersonAdapterMvi` | MVI-Variante |

## Tests

| Test | Inhalt |
| --- | --- |
| `PersonViewModelsTest` | Beide ViewModels: Rohwerte beim Tippen, jeder Zwischenstand von Doppelnamen, Trimmen bei Save, Cancel. Dazu `PersonForm.toPerson()` |
| `PersonScreenTest` (Gerät) | Speichern erst mit beiden Namen aktiv, nicht mit Leerzeichen allein. Der MVI-Adapter sendet Save und Cancel |

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Bewusst akzeptierte Einschränkungen

- **Es wird nichts gespeichert.** Speichern schreibt nur ins Log und in das Formular.

## Lernpfad

1. Geben Sie beide Namen ein und leeren Sie ein Feld wieder. Wann ist Speichern aktiv?
2. Wählen Sie `VERSION = 1` und drehen Sie das Gerät. Was bleibt von den Eingaben?
3. Wählen Sie `VERSION = 2` und wiederholen Sie die Drehung. Warum ist das Ergebnis anders?
4. Verfolgen Sie einen Buchstaben von `onValueChange` bis zurück ins Feld. Welche Funktionen durchläuft er bei MVVM und bei MVI?
5. Geben Sie ` Anna Lena ` mit Leerzeichen am Rand ein und speichern Sie. Wo verschwinden die Leerzeichen?
6. Ergänzen Sie testweise einen neuen Intent. Was meldet der Compiler im `when` von `onIntent`?

## Weiter mit A2_04

[A2_04_LazyColumn](../A2_04_LazyColumn/readme204_ger.md) zeigt eine Liste von Personen aus einer Room-Datenbank.
