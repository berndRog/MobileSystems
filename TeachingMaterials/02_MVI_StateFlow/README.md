# MVI und StateFlow

Referenz: [A2_03_TextField](../../A2_03_TextField/readme203_ger.md), [A2_04_LazyColumn](../../A2_04_LazyColumn/readme204_ger.md) und [A3_01_Material](../../A3_01_Material/readme301_ger.md).

Alle Apps ab A2_04 folgen dem Muster MVI. Die Daten fließen nur in eine Richtung:

```
Screen ──Intent──▶ ViewModel ──UiState──▶ Screen
                       │
                       └──Effect──▶ Adapter (Snackbar, Navigation)
```

> **Kernaussage:** Der Screen zeigt nur den UiState. Jede Änderung geht als Intent an das ViewModel.

## Der Weg zu MVI in Kapitel 2

| Projekt | Ort des Zustands | Neu |
|---|---|---|
| A2_01 | `remember`, `rememberSaveable`, dann `StateFlow` im ViewModel | State, Recomposition, State Hoisting |
| A2_03 | Im Adapter, dann ViewModel mit MVVM, dann mit MVI | Formular als unveränderliches Objekt, Intents |
| A2_04 | ViewModel mit Repository | Flow aus Room im UiState, Koin |
| A3_01 | ViewModel mit Ladefehler und Retry | Material-Formular, Validierung, `loadFailure` |

[Von A2_04 nach A3_01](Uebergang_A2_04_A3_01_ger.md) zeigt jede Änderung an UiState, Intents und Formular mit dem Code von vorher und nachher.

## Bausteine

| Baustein | Aufgabe |
|---|---|
| `PersonIntent`, `PeopleIntent` | Was der Nutzer tun kann, als `sealed interface` |
| `PersonUiState`, `PeopleUiState` | Unveränderlicher Zustand des Screens |
| ViewModel | Hält den UiState in einem privaten `MutableStateFlow` und veröffentlicht ihn als `StateFlow`. Einziger Eingang ist `onIntent()`. |
| Effect | Einmalige Anforderung: Snackbar, Navigation, Rückfrage |
| Adapter | Sammelt UiState mit `collectAsStateWithLifecycle` und Effects mit `EffectHandler` |
| Screen | Zustandslos: erhält den UiState und meldet Intents |

Dauerhafte Zustände wie Laden, Ladefehler und Formular stehen im UiState. Eine Meldung oder ein Seitenwechsel passiert einmal. Sie ist deshalb ein Effect. Das ViewModel kennt weder Compose noch Navigation.

Die Effects kommen in Kapitel 3 dazu: [A3_02_EffectHandling](../../A3_02_EffectHandling/readme302_ger.md). Der `EffectDelegate` aus Shared transportiert sie über einen Channel.

## Der Editor ab A4_01

Der Editor ist in A4_01, A5_01 und A5_10 gleich. Der `EditorMode` beschreibt, was er gerade tut, und legt die erlaubten Aktionen fest.

| Modus | Bedeutung | Erlaubte Aktionen |
|---|---|---|
| `Loading` | Die Person wird geladen | Cancel |
| `LoadFailed` | Die Person fehlt oder das Laden ist gescheitert | Cancel, bei `Failed` auch Retry |
| `Ready` | Das Formular ist bereit | Alle außer Retry |
| `ImportingImage` | Ein Galeriebild wird kopiert | Texteingabe, Cancel |
| `Saving` | Die Person wird gespeichert | Keine |

Der Modus wechselt vor dem Start der Coroutine. Ein zweiter Klick auf Save bleibt deshalb ohne Wirkung. Ein `sealed interface` verhindert sinnlose Kombinationen, die mit mehreren Booleans wie `isLoading` und `isSaving` möglich wären.

## Die Liste: Flow oder einzelner Abruf

| Projekt | Liste liest über | Neu laden |
|---|---|---|
| A2_04 bis A4_01 | Repository mit Flow aus Room | Room meldet jede Änderung |
| A5_01, A5_02 | ReadModel mit Flow aus Room | Room meldet jede Änderung |
| A5_10, A5_13 | ReadModel mit einem GET | Wenn die Liste aktiv wird und nach dem Löschen |

In A5_10 verwenden `Read` und `RetryLoad` dieselbe Funktion. Ein neuer Abruf bricht den laufenden ab. Die [Diagramme zu Retrofit](../06_Retrofit/Diagrams.md) zeigen den Ablauf.

## Tests

- `PersonEditorCourseTest` (A4_01, A5_01): Laden, Save, Fehler und Bildpfad im Editor
- `PeopleViewModelSwipeTest`: Rückfrage und Löschen
- `PeopleReadValidationTest` (A5_10): konkurrierende Abrufe und Neuladen nach dem Löschen

Wie diese Tests aufgebaut sind, zeigt [Testen](../00_Grundlagen/Testing_ger.md). Weitere Quellen stehen im [SourceIndex](../SourceIndex.md).
