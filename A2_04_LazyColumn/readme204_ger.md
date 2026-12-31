# A2_04_LazyColumn

[English](readme204.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt zeigt eine Liste von Personen in einer `LazyColumn`. Die Personen kommen aus einer Room-Datenbank. Ein ViewModel beobachtet sie über ein Repository. Löschen Sie eine Person, meldet Room die neue Liste, und der Screen folgt von selbst. Ein einfacher Editor legt neue Personen an. Koin verbindet die Klassen.

PeopleData liefert die Room-Datenbank mit DAO und die Beispieldaten.

Shared stellt `BaseActivity`, `Alog`, `newUuid` und `resultOf` bereit.

Vorausgesetzt werden State Hoisting, `StateFlow` und Intents aus [A2_03_TextField](../A2_03_TextField/readme203_ger.md).

## Lernziele

- Sie können eine Liste mit `LazyColumn` und `items` anzeigen.
- Sie können erklären, wozu ein stabiler `key` dient.
- Sie können einen Flow aus Room mit einem UiState verbinden.
- Sie können erklären, warum die Liste nach dem Löschen von selbst stimmt.
- Sie können die Aufgabe eines Repository beschreiben.
- Sie können Klassen mit Koin über den Konstruktor verbinden.

## Der Weg der Daten

`Room` → `PersonRepository.observeAll()` → `PeopleViewModel` → `PeopleUiState` → `PeopleAdapter` → `PeopleScreen`

Ein Klick auf das Icon einer Karte geht den umgekehrten Weg: `PersonCard` → `PeopleIntent.Remove` → `PeopleViewModel` → `PersonRepository.remove()` → Room. Die Karte meldet dabei nur die ID der Person. Das ViewModel prüft, ob die Person noch in der Liste steht, und das Repository löscht per ID. Danach sendet Room die neue Liste. Das ViewModel ändert den UiState beim Löschen deshalb nicht selbst.

## LazyColumn und key

Eine `LazyColumn` erzeugt nur die sichtbaren Elemente. `PeopleScreen` legt mit `items` für jede Person eine `PersonCard` an. Der `key` ist die ID der Person. So bleibt jede Karte an ihre Person gebunden, auch wenn sich die Positionen ändern.

`TestLazyColumn` vergleicht drei Arten, Elemente anzulegen:

| Aufruf | Zuordnung |
| --- | --- |
| `item { … }` | Genau ein Element |
| `items(count = …)` | Nach Position |
| `items(items = …, key = …)` | Nach ID |

## Drei Ansichten

`MainActivity` wählt die Ansicht über die Konstante `VERSION` im `companion object`. Voreingestellt ist `VERSION = 3`.

| `VERSION` | Ansicht | Inhalt |
| --- | --- | --- |
| 1 | `TestLazyColumn` | Spielplatz mit festen Daten |
| 2 | `PersonAdapter` + `PersonScreen` | Editor für Vor- und Nachname. Speichern legt die Person über das Repository an |
| 3 | `PeopleAdapter` + `PeopleScreen` | Liste aus Room mit Löschen |

Jede Ansicht legt ihren eigenen `Scaffold` an. Die Activity wählt nur aus. Der Editor arbeitet wie die MVI-Variante aus A2_03, hier mit `PersonViewModel`, `PersonIntent` und `PersonUiState` in `create_update`.

## Start der App

`MainApplication` startet Koin mit `appModule` und `databaseModulePerson` aus PeopleData. Danach füllt `SeedDatabase` eine leere Datenbank im Hintergrund mit Namen. Beim ersten Start ist die Liste deshalb kurz leer.

## Zwei Personenmodelle

| Modell | Ort | Aufgabe |
| --- | --- | --- |
| `Person` | Domain | Vorname, Nachname, ID |
| `PersonDto` (PeopleData) | Room | Zeile der Tabelle, hier ohne E-Mail, Telefon und Bild |

`mappings.kt` wandelt beide ineinander um. ViewModel und Screen kennen nur `Person`.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `MainApplication` | Startet Koin und die Beispieldaten |
| `appModule` | Verbindet Repository und die beiden ViewModels |
| `MainActivity` | Holt die ViewModels und wählt über `VERSION` die Ansicht |
| `PeopleAdapter`, `PeopleScreen`, `PersonCard` | Zeigen die Liste |
| `PeopleViewModel` | Beobachtet die Liste und löscht |
| `PersonAdapter`, `PersonScreen`, `InputName` | Zeigen den Editor |
| `PersonViewModel` | Hält das Formular und legt eine Person an |
| `PersonRepository` | Grenze zwischen Domain und Room. Liefert Fehler als `Result` |
| `SeedDatabase`, `Seed` (PeopleData) | Füllen eine leere Datenbank beim Start |
| `TestLazyColumn` | Spielplatz mit festen Daten |

## Tests

| Test | Inhalt |
| --- | --- |
| `PersonMappingsTest` | `Person` → `PersonDto` → `Person` behält ID und Namen |
| `PeopleScreenTest` (Gerät) | Die Karte zeigt den Namen und meldet Klick und Löschen |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Bewusst akzeptierte Einschränkungen

- **Ein Klick auf die Karte hat keine Wirkung.** `Update` steht nur im Log. Navigation folgt in A3_03.
- **Löschen geschieht sofort,** ohne Rückfrage.
- **Fehler stehen nur im Log.**
- **Jedes Speichern im Editor legt eine neue Person an.** Das Formular behält danach die Namen. Ein zweiter Klick legt dieselben Namen noch einmal an.
- **Beispieldaten kommen wieder.** Löschen Sie alle Personen, füllt der nächste Start die Datenbank neu.

## Lernpfad

1. Starten Sie die App und löschen Sie eine Person. Verfolgen Sie den Klick bis zur neuen Liste.
2. Suchen Sie die Stelle, an der der UiState nach dem Löschen neu entsteht. Warum steht sie nicht in `remove`?
3. Wählen Sie `VERSION = 1`. Was zeigen die drei Abschnitte von `TestLazyColumn`?
4. Entfernen Sie in `PeopleScreen` testweise den `key`. Was ändert sich im Log der Recomposition beim Löschen?
5. Öffnen Sie `appModule`. Woher kommt das DAO, das `PersonRepository` erhält?
6. Wählen Sie `VERSION = 2` und legen Sie eine Person an. Wechseln Sie zu `VERSION = 3`. Wo steht die neue Person in der Liste?

## Weiter mit A3_01

[A3_01_Material](../A3_01_Material/readme301_ger.md) baut einen Editor mit Material 3, Validierung und zwei Sprachen.
