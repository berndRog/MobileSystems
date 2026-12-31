# A3_05_SwipeDeleteUndo

[English](readme305.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt ersetzt die Rückfrage vor dem Löschen durch Undo. Wischen nach links blendet eine Person sofort aus. Eine Snackbar bietet Rückgängig an. Erst wenn sie ohne Undo endet, löscht die App die Person. Das Projekt ist eine optionale Vertiefung zu [A3_04_SwipeGestures](../A3_04_SwipeGestures/readme304_ger.md).

Shared stellt fertige Infrastruktur bereit: `SwipeCard`, `VisualRemovalDelegate`, `ScrollToItemIfNotVisible`, Effect-Versand, `resultOf` und Navigation.

PeopleData liefert die Room-Datenbank mit DAO und die Beispieldaten.

Vorausgesetzt wird der Ablauf aus A3_04: Geste, Intent, ViewModel, Effect und Snackbar. Der Editor ist derselbe wie dort.

## Lernziele

- Sie können Ausblenden und Löschen voneinander trennen.
- Sie können `Remove`, `ShowUndo`, `UndoRemove` und `CommitRemove` im Ablauf einordnen.
- Sie können begründen, warum Undo hier keinen Write braucht.
- Sie können nach einem Fehler den sichtbaren Zustand wiederherstellen.
- Sie können einen einmaligen Auftrag im UiState ablegen und bestätigen.
- Sie können Rückfrage und Undo aus Sicht des Nutzers vergleichen.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `SwipeCard` (Shared) | Erkennt die Geste und zeigt Farbe und Symbol |
| `VisualRemovalDelegate` (Shared) | Merkt sich, welche Einträge ausgeblendet sind |
| `ScrollToItemIfNotVisible` (Shared) | Scrollt zu einer Zeile, wenn sie nicht zu sehen ist |
| `PeopleScreen` | Zeigt Ladeanzeige, Fehler oder Liste und meldet Gesten über Callbacks |
| `PersonCard` | Zeigt eine Person |
| `PeopleAdapter` | Macht aus Callbacks Intents und gibt Effects weiter |
| `PeopleViewModel` | Beobachtet die Liste, blendet Personen aus und wieder ein, löscht zuletzt |
| `PersonAdapter`, `PersonScreen` | Zeigen den Editor |
| `PersonViewModel` | Steuert Laden, Eingabe, Save und Cancel |
| `PersonForm` | Hält die Eingaben, auch unfertige |
| `PersonValidator` | Liefert `null` oder eine Fehlermeldung |
| `PersonRepository` | Beobachtet die Liste, lädt und schreibt einzelne Personen |
| `SeedDatabase`, `Seed` (PeopleData) | Füllen eine leere Datenbank beim Start |
| `AppNavigation` | Verbindet Navigation, ViewModels und Snackbar |

Die Bilder sind feste Beispielbilder.

## Rückfrage und Undo im Vergleich

| | A3_04 | A3_05 |
| --- | --- | --- |
| Nach dem Wischen | Die Zeile bleibt stehen | Die Zeile verschwindet sofort |
| Aktion der Snackbar | Löscht die Person | Holt die Person zurück |
| Ende ohne Aktion | Die Person bleibt erhalten | Die App löscht die Person |
| Intents | `RequestRemove`, `ConfirmRemove` | `Remove`, `UndoRemove`, `CommitRemove` |

Wischen nach rechts öffnet wie bisher den Editor.

## Löschen mit Undo

1. Wischen nach links sendet `Remove`.
2. Das ViewModel blendet die Person aus und sendet den Effect `ShowUndo`.
3. `AppNavigation` zeigt eine Snackbar mit Rückgängig.
4. Das Ergebnis der Snackbar bestimmt den nächsten Intent:

| Ergebnis | Intent | Folge |
| --- | --- | --- |
| Rückgängig | `UndoRemove` | Die Person erscheint wieder. Das Repository wird nicht aufgerufen |
| Snackbar endet ohne Aktion | `CommitRemove` | Das Repository löscht die Person |

Scheitert das Löschen, erscheint die Person wieder. Dazu kommt eine Fehlermeldung.

Undo braucht keinen Write, denn in Room steht die Person noch. Sie behält deshalb auch ihre ID.

## Zwei Listen

Das ViewModel unterscheidet zwei Dinge: die Personen aus Room und die Personen, die zu sehen sind. Den Unterschied verwaltet `VisualRemovalDelegate`. Er merkt sich die ausgeblendeten IDs.

`visibleItems()` liefert die Liste für den UiState. Schickt Room in der Zwischenzeit eine neue Liste, bleibt die Person trotzdem ausgeblendet.

Der Delegate kennt weder Repository noch Compose. Er löscht nichts und zeigt nichts an. Beides steuert das ViewModel.

## Zurück zur Person scrollen

Nach Undo oder nach einem Fehler kann die Zeile außerhalb des sichtbaren Bereichs liegen. Das ViewModel setzt dann `restoredPersonId` im UiState. `ScrollToItemIfNotVisible` scrollt bei Bedarf zu dieser Zeile. Danach meldet der Screen `RestoreHandled`, und der Wert wird wieder `null`.

Stabile Keys sind dafür nötig. Ein Index zeigt nach dem Entfernen vielleicht schon auf eine andere Person.

## Editor

Der Editor stimmt mit A3_04 überein. Dort stehen auch die [drei Personenmodelle](../A3_04_SwipeGestures/readme304_ger.md#drei-personenmodelle).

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
| `ShowUndo(…)` | Snackbar mit Rückgängig |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, danach Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowMessage`, `ShowError` | Snackbar |

Weitere Erklärungen stehen in den [Folien zur Navigation](../TeachingMaterials/03_Navigation3/Slides_SharedSingleNavigation_ger.md).

## Bewusst akzeptierte Einschränkungen

- **Ungespeicherte Eingaben gehen verloren,** wenn Android den Prozess beendet. Der Backstack wird wiederhergestellt, das Formular nicht.
- **Nach einer Drehung beginnt die Snackbar von vorn.** Die Snackbar endet mit der Activity. Das ViewModel merkt sich die offenen Undos, und `AppNavigation` zeigt sie danach erneut. Die Anzeigezeit läuft dann noch einmal ganz.
- **Auch ein Ende der App löscht nicht.** Solange die Snackbar sichtbar ist, steht die Person in Room.
- **Mehrere Snackbars warten aufeinander.** Wer schnell mehrere Personen wischt, sieht die Meldungen nacheinander.
- **Bilddateien bleiben liegen,** wenn Sie eine Person löschen.
- **Ein Update ohne Treffer fällt nicht auf.** Das DAO aus PeopleData meldet nicht, wie viele Zeilen es geändert hat.
- **Beispieldaten kommen wieder.** Löschen Sie alle Personen, füllt der nächste Start die Datenbank neu.
- **Künstliche Wartezeiten** machen Laden und Speichern sichtbar. `AppTiming` legt sie fest, Unit-Tests setzen sie auf null.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Beide Wischgesten, Liste, Undo ohne Write, Laden, Formular und Person umwandeln, Navigation |
| `validation`-Pakete | Aufbereiten der Eingaben, Fehlerfälle beim Laden, Speichern und Löschen, Cancellation, Retry, System Back, State Restoration, Löschen nach Ablauf der Snackbar, Scrollen nach Undo, Undo nach einer Drehung |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

`PeopleUndoCourseTest` prüft, dass Undo ohne Write auskommt. `PeopleUndoValidationTest` prüft das Löschen nach Ablauf und den Fehlerfall. `PeopleUndoRecreationTest` prüft Undo, Löschen und Fehlerfall nach einer Drehung.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Wischen Sie eine Person nach links. Was ändert sich auf dem Bildschirm, und was in Room?
2. Wählen Sie Rückgängig. Verfolgen Sie `UndoRemove` bis zur sichtbaren Liste.
3. Wischen Sie erneut und warten Sie das Ende der Snackbar ab. Wann ruft das ViewModel das Repository auf?
4. Vergleichen Sie `showAction` in `AppNavigation` mit A3_04. Welche Rolle hat `onDismiss` hier?
5. Wechseln Sie zum Editor, während die Snackbar sichtbar ist. Warum kommt `CommitRemove` trotzdem an?
6. Drehen Sie das Gerät, während die Snackbar sichtbar ist. Woher weiß `AppNavigation`, dass sie erneut erscheinen muss?
7. Lesen Sie `VisualRemovalDelegate`. Warum braucht er ausgeblendete IDs und vorgemerkte Einträge?
8. Lesen Sie `PeopleUndoCourseTest`. Woran erkennt der Test, dass kein Write stattfand?
9. Wann ist eine Rückfrage besser als Undo? Nennen Sie je ein Beispiel.

Wenn die Zeit knapp ist, genügen die Schritte 1 bis 4.

## Weiter mit A4_01

[A4_01_ImagePicker](../A4_01_ImagePicker/readme401_ger.md) ergänzt den Editor um Bilder aus Galerie und Kamera. Dort wird das Löschen wieder mit einer Rückfrage bestätigt.
