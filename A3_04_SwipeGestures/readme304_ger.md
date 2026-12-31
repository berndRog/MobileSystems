# A3_04_SwipeGestures

[English](readme304.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt ergänzt die Personenliste um zwei Wischgesten. Wischen nach rechts öffnet eine Person. Wischen nach links fragt, ob sie gelöscht werden soll. Es baut auf [A3_03_Navigation](../A3_03_Navigation/readme303_ger.md) auf.

Shared stellt fertige Infrastruktur bereit: `SwipeCard`, Effect-Versand, `resultOf` und Navigation.

PeopleData liefert die Room-Datenbank mit DAO und die Beispieldaten.

Vorausgesetzt werden `LazyColumn`, State Hoisting, MVI mit UiState und Effects sowie Navigation 3 und Snackbar.

## Lernziele

- Sie können Zeilen einer Liste mit `SwipeCard` um Gesten ergänzen.
- Sie können eine Geste über einen Callback in einen Intent übersetzen.
- Sie können eine Rückfrage vor dem Löschen umsetzen.
- Sie können begründen, warum Löschen zwei Intents braucht.
- Sie können erklären, wozu eine `LazyColumn` stabile Keys braucht.
- Sie können aus einem `EditorMode` ableiten, welche Aktionen erlaubt sind.
- Sie können Formularwerte von einer gültigen Person unterscheiden.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `SwipeCard` (Shared) | Erkennt die Geste und zeigt Farbe und Symbol |
| `PeopleScreen` | Zeigt Ladeanzeige, Fehler oder Liste und meldet Gesten über Callbacks |
| `PersonCard` | Zeigt eine Person |
| `PeopleAdapter` | Macht aus Callbacks Intents und gibt Effects weiter |
| `PeopleViewModel` | Beobachtet die Liste, fragt nach und löscht |
| `PersonAdapter`, `PersonScreen` | Zeigen den Editor |
| `PersonViewModel` | Steuert Laden, Eingabe, Save und Cancel |
| `PersonForm` | Hält die Eingaben, auch unfertige |
| `PersonValidator` | Liefert `null` oder eine Fehlermeldung |
| `PersonRepository` | Beobachtet die Liste, lädt und schreibt einzelne Personen |
| `SeedDatabase`, `Seed` (PeopleData) | Füllen eine leere Datenbank beim Start |
| `AppNavigation` | Verbindet Navigation, ViewModels und Snackbar |

Die Bilder sind feste Beispielbilder.

## Drei Personenmodelle

| Modell | Ort | Aufgabe | E-Mail und Telefon |
| --- | --- | --- | --- |
| `PersonForm` | Editor | Eingaben während des Tippens | `String`, leer statt `null` |
| `Person` | Domain, auch in der Liste | Geprüfter Datensatz | `String?`, `null` heißt: nicht angegeben |
| `PersonDto` (PeopleData) | Room | Zeile der Tabelle | `String?` |

Beim Laden wird aus `Person` ein `PersonForm`. Save geht den umgekehrten Weg. Beim Tippen bleibt jeder Text unverändert. Nur so lassen sich `Anna Lena` und `0511 123` eingeben. Leerzeichen am Rand entfernt erst Save.

## Zwei Gesten

| Geste | Richtung | Intent | Folge |
| --- | --- | --- | --- |
| Wischen nach rechts | `StartToEnd` | `Update(personId)` | Der Editor öffnet sich |
| Wischen nach links | `EndToStart` | `RequestRemove(personId)` | Eine Snackbar fragt nach |

Der Weg einer Geste ist immer derselbe:

`SwipeCard` → Callback in `PeopleScreen` → Intent in `PeopleAdapter` → `PeopleViewModel`

Jede Station kennt nur ihre Nachbarn. `SwipeCard` weiß nichts von Personen. `PeopleScreen` weiß nichts von Navigation oder Datenbank.

## SwipeCard

`SwipeCard` ergänzt einen beliebigen Inhalt um die Gesten. Den Inhalt übergibt der Aufrufer als Lambda, hier die `PersonCard`.

Während des Wischens zeigen Farbe und Symbol, was geschehen wird. Nach der Geste springt die Karte zurück. Erst dann ruft sie den Callback auf. Die Zeile bleibt also stehen, bis die Person wirklich gelöscht ist.

## Löschen mit Rückfrage

1. Wischen nach links sendet `RequestRemove`.
2. Das ViewModel sendet den Effect `ConfirmRemove` mit Text und ID.
3. `AppNavigation` zeigt eine Snackbar mit Aktion.
4. Die Aktion sendet den Intent `ConfirmRemove`.
5. Das Repository löscht die Person.
6. Room sendet eine neue Liste. `animateItem()` zeigt die Änderung als Bewegung.

Verschwindet die Snackbar ohne Aktion, bleibt die Person erhalten. Das ViewModel entfernt die Person nie selbst aus dem UiState. Room bleibt die einzige maßgebliche Datenquelle.

## Editor

| Modus | Bedeutung | Erlaubte Aktionen |
| --- | --- | --- |
| `Loading` | Die Person wird geladen | Cancel |
| `LoadFailed` | Die Person fehlt oder das Laden ist gescheitert | Cancel, bei `Failed` auch Retry |
| `Ready` | Das Formular ist bereit | Alle außer Retry |
| `Saving` | Room speichert die Person | Keine |

`EditorMode` ist ein `sealed interface`. `LoadFailed` trägt den Ladefehler selbst, ein eigenes Fehlerfeld im UiState gibt es nicht. `allows()` prüft die Regeln der Tabelle an einer Stelle. Der Modus wechselt vor dem Start der Coroutine. Ein zweiter Klick auf Save bleibt deshalb ohne Wirkung.

**Save:** Formular aufbereiten → prüfen → in `Person` umwandeln → Repository → DAO. Nach einem Erfolg sendet das ViewModel `Saved`. Bei einem Fehler bleiben die Eingaben erhalten.

**Cancel:** Das ViewModel sendet `Cancelled`. Room bleibt unverändert. System Back übernimmt NavDisplay mit Vorschau und `PopReason.CANCEL`. Nur während `Saving` fängt der Adapter Back ab und verwirft es.

Der Pfeil in der TopAppBar speichert. Nach einem Ladefehler bricht er ab.

## Effects und Navigation

| Effect | `AppNavigation` |
| --- | --- |
| `NavigateTo(personId)` | Öffnet den Editor, ohne ID für eine neue Person |
| `ConfirmRemove(…)` | Snackbar mit Aktion |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, danach Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowMessage`, `ShowError` | Snackbar |

Weitere Erklärungen stehen in den [Folien zur Navigation](../TeachingMaterials/03_Navigation3/Slides_SharedSingleNavigation_ger.md).

## Bewusst akzeptierte Einschränkungen

- **Ungespeicherte Eingaben gehen verloren,** wenn Android den Prozess beendet. Der Backstack wird wiederhergestellt, das Formular nicht.
- **Bilddateien bleiben liegen,** wenn Sie eine Person löschen.
- **Ein Update ohne Treffer fällt nicht auf.** Das DAO aus PeopleData meldet nicht, wie viele Zeilen es geändert hat.
- **Beispieldaten kommen wieder.** Löschen Sie alle Personen, füllt der nächste Start die Datenbank neu.
- **Künstliche Wartezeiten** machen Laden und Speichern sichtbar. `AppTiming` legt sie fest, Unit-Tests setzen sie auf null.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Beide Wischgesten, Liste, Löschen, Laden, Formular und Person umwandeln, Navigation |
| `validation`-Pakete | Aufbereiten der Eingaben, Fehlerfälle beim Laden, Speichern und Löschen, Cancellation, Retry, System Back und State Restoration |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

`SwipeCourseTest` prüft, welchen Intent jede Geste auslöst. Die Technik von `SwipeCard` selbst prüft Shared.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Wischen Sie in beide Richtungen. Beobachten Sie Farbe, Symbol und Karte.
2. Verfolgen Sie Wischen nach rechts von `SwipeCard` bis zum geöffneten Editor.
3. Wischen Sie nach links und lassen Sie die Snackbar verschwinden. Was ist passiert, und was nicht?
4. Bestätigen Sie das Löschen. An welcher Stelle verschwindet die Zeile, und wer löst das aus?
5. Erklären Sie, warum `RequestRemove` und `ConfirmRemove` zwei Intents sind.
6. Geben Sie `Anna Lena` ein. Welche Werte stehen nacheinander in `PersonForm`, und wann entsteht eine `Person`?
7. Verwenden Sie `SwipeCard` mit einer anderen Karte. Was müssen Sie ändern?
8. Lesen Sie `SwipeCourseTest` und `PeopleDeleteCourseTest`. Welcher Teil des Ablaufs ist jeweils abgesichert?

## Weiter mit A3_05

[A3_05_SwipeDeleteUndo](../A3_05_SwipeDeleteUndo/readme305_ger.md) löscht ohne Rückfrage und bietet danach Undo an. Vergleichen Sie beide Wege aus Sicht des Nutzers.
