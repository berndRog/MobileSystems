# A5_01_PeopleRoom3

## Ziel und Voraussetzungen

Das Projekt speichert Personen lokal mit Room 3. Eine Liste zeigt alle Personen. Ein Editor legt Personen an und ändert sie. Beide Screens folgen dem Muster MVI mit unidirektionalem Datenfluss.

UI, ViewModels und Navigation sind dieselben wie in [A4_01_ImagePicker](../A4_01_ImagePicker/readme401_ger.md). Neu sind die eigene Data-Schicht mit Room und das ReadModel für die Liste.

Die Persistenz liegt vollständig in diesem Projekt. Shared stellt fertige Infrastruktur bereit: Bildspeicher, Picker, Effect-Versand, `resultOf` und Navigation.

Vorausgesetzt werden Data Classes und Nullability in Kotlin, Grundlagen in SQL, Coroutines und Flow, State Hoisting in Compose sowie Constructor Injection mit Koin.

## Lernziele

- Sie können Entity, DAO und Datenbank mit Room definieren.
- Sie können Formular, Entity, DTO und Listenwert unterscheiden.
- Sie können eine Aktion vom Intent bis zum neuen UiState verfolgen.
- Sie können ein `Result` mit `onSuccess` und `onFailure` verarbeiten.
- Sie können aus einem `EditorMode` ableiten, welche Aktionen erlaubt sind.
- Sie können dauerhafte Zustände von einmaligen Effects unterscheiden.
- Sie können den gespeicherten Bildpfad vom Lebenslauf der Datei trennen.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `MainApplication` | Startet Koin und öffnet Room im Hintergrund |
| `di/appModules.kt` | Verbindet Datenbank, DAO, Repository, ReadModel und ViewModels |
| `di/effectModule.kt` | Liefert jedem ViewModel einen eigenen `EffectDelegate` |
| `PersonForm` | Hält Eingaben und den aktuellen Bildpfad |
| `PersonValidator` | Liefert `null` oder eine Fehlermeldung |
| `Person` | Entity der Domain |
| `PersonDto` | Zeile der Tabelle `Person` |
| `PersonListItem` | Werte für die Liste |
| `PersonRepository` | Lädt und schreibt einzelne Personen |
| `PersonReadModel` | Beobachtet die Liste als Flow |
| `PersonViewModel` | Steuert Laden, Eingabe, Bildimport, Save und Cancel |
| `PeopleViewModel` | Beobachtet die Liste und löscht nach einer Bestätigung |
| Adapter und Screens | Verbinden ViewModel, Android-Technik und Darstellung |
| `AppNavigation` | Verbindet Navigation, ViewModels und Snackbar |

Die ViewModels verwenden Repository und ReadModel direkt. Ein lokaler Write braucht nur einen Aufruf des DAO. Deshalb gibt es hier keine Use Cases. Ein Use Case lohnt sich, wenn mehrere fachliche Schritte zusammengehören, zum Beispiel Bild-Upload und Speichern über eine REST-API.

## Room

| Spalte | Kotlin-Typ | Bedeutung |
| --- | --- | --- |
| `id` | `String` | Primary Key |
| `firstName`, `lastName` | `String` | Name |
| `email`, `phone` | `String?` | Optionale Kontaktdaten |
| `imagePath` | `String?` | Pfad zu einer Bilddatei im privaten Verzeichnis |

Room erzeugt die Implementierungen von `AppDatabase` und `IPersonDao` beim Kompilieren mit KSP. Koin konfiguriert die Datenbank `people51.db` mit Version 1.

- `observeAll()` liefert einen Flow. Room sendet nach jedem Write eine neue, sortierte Liste.
- `insert()` verwendet `OnConflictStrategy.ABORT`. So überschreibt ein Create keine vorhandene Person.
- `update()` und `deleteById()` liefern die Zahl der betroffenen Zeilen. Das Repository prüft diese Zahl.

`SeedDatabase.onCreate()` legt die Beispieldaten an. Room ruft diese Funktion nur beim Anlegen der Datenbank auf. Eine später geleerte Tabelle bleibt leer. Schema und Beispieldaten entstehen in einer Transaktion. Die Bilddateien gehören nicht dazu.

## Result und Cancellation

| Ergebnis | Bedeutung |
| --- | --- |
| `Result.success(person)` | Room hat die Person gefunden |
| `Result.success(null)` | Room kennt diese ID nicht |
| `Result.failure(…)` | Der Zugriff ist gescheitert |

Das Repository wandelt erwartbare Fehler mit `resultOf` in `Result.failure` um. Eine `CancellationException` wirft es weiter. Das ViewModel verarbeitet beide Fälle direkt mit `onSuccess` und `onFailure`. Es braucht dafür kein `try` und kein `catch`.

## Editor

Der `EditorMode` beschreibt, was der Editor gerade tut.

| Modus | Bedeutung | Erlaubte Aktionen |
| --- | --- | --- |
| `Loading` | Die Person wird geladen | Cancel |
| `LoadFailed` | Die Person fehlt oder das Laden ist gescheitert | Cancel, bei `Failed` auch Retry |
| `Ready` | Das Formular ist bereit | Alle außer Retry |
| `ImportingImage` | Ein Galeriebild wird kopiert | Texteingabe, Cancel |
| `Saving` | Room speichert die Person | Keine |

`EditorMode` ist ein `sealed interface`. `LoadFailed` trägt den Ladefehler selbst, ein eigenes Fehlerfeld im UiState gibt es nicht. `allows()` prüft die Regeln der Tabelle an einer Stelle. Der Modus wechselt vor dem Start der Coroutine. Ein zweiter Klick auf Save bleibt deshalb ohne Wirkung.

**Laden:** `load()` liest die Person über das Repository. Das Formular erscheint erst nach einem Erfolg. `NotFound` und `Failed` bleiben im Modus `LoadFailed` sichtbar.

**Eingabe:** Das Formular hält Rohwerte. Auch `"Anna "` bleibt während der Eingabe erhalten. Die Felder zeigen Hinweise, ändern den Text aber nicht.

**Save:** Formular aufbereiten → prüfen → Person als Snapshot bilden → Repository → DAO. Nach einem Erfolg sendet das ViewModel `Saved`. Bei einem Fehler wird der Editor wieder `Ready`, und das Formular bleibt erhalten.

**Cancel:** Das ViewModel sendet `Cancelled`. Room bleibt unverändert. System Back übernimmt NavDisplay mit Vorschau und `PopReason.CANCEL`. Nur während `Saving` fängt der Adapter Back ab und verwirft es.

Nach `Saved` oder `Cancelled` nimmt das ViewModel keine Intents mehr an. Das ist nötig, weil der Entry bis zum Ende der Exit-Animation bestehen bleibt.

## Bilder

Room speichert nur den Bildpfad. Die Datei liegt im privaten Verzeichnis der App.

| Aktion | Folge im Formular | Folge für Dateien |
| --- | --- | --- |
| Galerie | Neuer Pfad nach dem Kopieren | Eine neue Datei entsteht |
| Kamera | Neuer Pfad nach der Aufnahme | Der Picker hat die Datei schon angelegt |
| Bild entfernen | Pfad wird `null` | Die Datei bleibt liegen |
| Save | Room übernimmt den aktuellen Pfad | Keine Änderung |
| Cancel | Room behält den alten Pfad | Keine Änderung |

## Liste

Der Flow aus Room läuft über das ReadModel zum `PeopleViewModel`. Nach einem Write zeigt die Liste die Änderung ohne weiteren Aufruf. Bei einem Lesefehler endet der Flow. Retry beendet die alte Beobachtung und startet eine neue. Ladeanzeige, Ladefehler und Retry zeigt der `PeopleScreen`.

**Öffnen:** Wischen nach rechts → `Update` → Effect `NavigateTo` → Editor. Tippen auf eine Karte öffnet nichts.

**Löschen:** Wischen nach links → `RequestRemove` → Effect `ConfirmRemove` → Snackbar mit Aktion → Intent `ConfirmRemove` → `_repository.remove(id)`. Verschwindet die Snackbar ohne Aktion, bleibt die Person erhalten. Die Zeile verschwindet erst, wenn Room die neue Liste sendet.

## Effects und Navigation

| Effect des Editors | `AppNavigation` |
| --- | --- |
| `Saved(fullName)` | `navigateBack(…, PopReason.SAVE)`, danach Snackbar |
| `Cancelled` | `navigateBack(…, PopReason.CANCEL)` |
| `ShowError(message)` | Snackbar, solange der Visit aktiv ist |

`Saved` und `Cancelled` beschreiben das fachliche Ende. `PopReason` gehört zu Shared und wählt nur die Animation. Die Übersetzung steht in `AppNavigation`.

`NavigationKeys.kt` enthält die Ziele `PeopleKey` und `PersonKey`. Jeder Visit eines `PersonKey` hat eine eigene `entryId`. So kann ein alter Callback keinen neuen Visit schließen. State, Navigator und Display kommen aus Shared.

Jeder Adapter besitzt sein Scaffold mit TopAppBar und SnackbarHost. Nur der aktive Entry zeigt einen SnackbarHost. Der gemeinsame Zustand liegt in `AppNavigation`. Eine Meldung übersteht deshalb den Wechsel zwischen Editor und Liste.

Weitere Erklärungen stehen in den [Lehrmaterialien zur Navigation](../TeachingMaterials/03_Navigation3/README.md).

## Bewusst akzeptierte Einschränkungen

Das Projekt ist ein Lehrbeispiel. Es verzichtet auf zusätzlichen Code für seltene Fälle mit harmloser Folge.

- **Bilddateien bleiben liegen.** Das gilt nach Cancel, nach dem Ersetzen oder Entfernen eines Bildes und nach dem Löschen einer Person. In einer echten App müssen Fotos gelöschter Personen entfernt werden.
- **Ein Kameraergebnis kann verloren gehen.** Beendet Android die App während der Aufnahme, lädt der Editor die Person danach neu. Ein Ergebnis während `Loading` verwirft er ohne Meldung.
- **Ungespeicherte Eingaben gehen verloren,** wenn Android den Prozess beendet. Der Backstack wird wiederhergestellt, das Formular nicht.
- **Ein auslaufender Editor** kann seinen UiState noch kurz ändern. Er schreibt aber nichts mehr und sendet keine Meldung.
- **Künstliche Wartezeiten** machen Laden und Speichern sichtbar. `AppTiming` legt sie fest, Unit-Tests setzen sie auf null.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Mapping, Validierung, DAO, Repository, ViewModel, Compose, Bildimport und Navigation |
| `validation`-Pakete | Fehlerfälle, Cancellation, Seed, Löschbestätigung, System Back und State Restoration |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

Kurstests sind kurz und eignen sich zum Nachbauen. Validierungstests sichern die Musterlösung ab.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lehrmaterialien

Die Lehrmaterialien erklären das Thema über mehrere Projekte hinweg: [Room 3](../TeachingMaterials/05_Room3/README.md), [Koin](../TeachingMaterials/00_Grundlagen/Koin_ger.md) und [Testen](../TeachingMaterials/00_Grundlagen/Testing_ger.md).

## Lernpfad

1. Ordnen Sie `PersonForm`, `Person`, `PersonDto` und `PersonListItem` ihren Schichten zu.
2. Verfolgen Sie eine Namensänderung vom Textfeld bis zum UiState.
3. Verfolgen Sie `load()` mit Person, mit `null` und mit einem Fehler.
4. Verfolgen Sie `save()` vom Formular bis zur neuen Liste.
5. Erklären Sie, warum ein zweiter Klick auf Save nichts schreibt.
6. Wechseln Sie ein Bild und brechen Sie ab. Prüfen Sie Room und das Bildverzeichnis.
7. Verfolgen Sie das Löschen vom Wischen bis zur neuen Liste.
8. Erklären Sie, warum eine geleerte Datenbank nach einem Neustart leer bleibt.
