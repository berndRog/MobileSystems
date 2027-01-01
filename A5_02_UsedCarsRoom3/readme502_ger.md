# A5_02_UsedCarsRoom3

[English](readme502.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt erweitert [A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501_ger.md) um zwei Tabellen. Personen verkaufen Autos, und Personen fahren Autos Probe. Im Mittelpunkt stehen Beziehungen in Room: eine 1:N- und eine M:N-Beziehung, Fremdschlüssel und JOINs.

Die App hat drei Tabs: Personen, Autos und Probefahrten. Alle drei Editoren folgen demselben Muster wie in A5_01.

Vorausgesetzt werden Entity, DAO, Repository und ReadModel aus A5_01, Grundlagen in SQL sowie der Editor mit `EditorMode`.

## Lernziele

- Sie können eine 1:N-Beziehung mit einem Fremdschlüssel modellieren.
- Sie können eine M:N-Beziehung mit einer eigenen Tabelle auflösen.
- Sie können mit JOIN und LEFT JOIN Werte aus mehreren Tabellen lesen.
- Sie können die Wirkung von `RESTRICT` und eindeutigen Indizes erklären.
- Sie können begründen, wann sich ein Use Case lohnt.
- Sie können mehrere Bilder importieren und einzelne Fehler abfangen.
- Sie können mehrere Tabs mit eigenen Backstacks einbinden.
- Sie können aus einem Editor einen zweiten Editor öffnen.

## Datenmodell

```mermaid
erDiagram
    Person |o--o{ Car : verkauft
    Person ||--o{ TDrive : faehrt
    Car ||--o{ TDrive : "wird gefahren"
```

| Tabelle | Fremdschlüssel | Bedeutung |
| --- | --- | --- |
| `Person` | keiner | Verkäufer oder Fahrer |
| `Car` | `personId` (darf `null` sein) | Auto mit seinem Verkäufer |
| `TDrive` | `personId`, `carId` | Probefahrt mit Fahrer, Auto, Startzeit und Status |

**1:N, Verkäufer und Autos:** Eine Person verkauft mehrere Autos. Ein Auto hat höchstens einen Verkäufer. Der Fremdschlüssel steht deshalb beim Auto. Die Spalte erlaubt `null`, der Editor verlangt aber immer einen Verkäufer.

**M:N, Fahrer und Autos:** Eine Person fährt mehrere Autos, ein Auto wird von mehreren Personen gefahren. Dafür braucht es die Tabelle `TDrive`. Sie enthält auch eigene Werte, nämlich Startzeit und Status.

Verkäufer und Fahrer sind zwei verschiedene Rollen. Ada verkauft einen Golf. Grace fährt ihn Probe. Der Golf steht bei Adas angebotenen Autos und in der Probefahrt von Grace.

## Regeln und wer sie prüft

| Regel | Prüft | Folge |
| --- | --- | --- |
| Pflichtfelder sind ausgefüllt | Validator | Meldung, kein Write |
| Verkäufer, Fahrer und Auto existieren | Fremdschlüssel | Room lehnt den Write ab |
| Eine Person mit Autos oder Probefahrten bleibt | `RESTRICT` | Room lehnt das Löschen ab |
| Ein Auto mit Probefahrten bleibt | `RESTRICT` | Room lehnt das Löschen ab |
| Ein Auto hat je Startzeit nur eine Probefahrt | Eindeutiger Index | Room lehnt den Write ab |
| Zwischen zwei Probefahrten eines Autos liegen mehr als 30 Minuten | `TDriveUcSave` | Meldung mit der nächsten freien Zeit |

Jede Regel steht dort, wo sie am sichersten geprüft wird. Die Datenbank gilt immer, auch wenn eine Prüfung in der App fehlt. Einen zeitlichen Abstand kann ein Index aber nicht prüfen. Dafür gibt es den Use Case.

Die App prüft vor dem Löschen nicht, ob Probefahrten existieren. Sie versucht es, und Room lehnt ab. Das Repository macht daraus `Result.failure`, und die Liste zeigt eine Meldung.

## Lesen mit JOINs

| Funktion im DAO | Frage | Art |
| --- | --- | --- |
| `observeAllWithSeller()` | Welche Autos gibt es, und wer verkauft sie? | LEFT JOIN, Flow |
| `observeAllWithDriverAndCar()` | Wer fährt wann welches Auto? | JOIN über drei Tabellen, Flow |
| `findByPersonId()` | Welche Autos verkauft diese Person? | Filter, einmalig |
| `findByIdWithCars()` | Person mit ihren angebotenen Autos | JOIN, Multimap, nur für Tests |
| `findWithTestDriveCars()` | Person mit den gefahrenen Autos | JOIN über `TDrive`, Multimap, nur für Tests |

Ein JOIN liefert nur Zeilen mit einem Partner. Der LEFT JOIN behält auch Autos ohne Verkäufer.

Eine Multimap hat den Typ `Map<PersonDto, List<CarDto>>`. Room fasst die Zeilen einer Person zusammen. Hat die Person keine Autos, ist die Map leer.

Room beobachtet alle Tabellen einer Abfrage. Ändern Sie den Namen eines Verkäufers, ändert sich auch die Liste der Autos.

## Ein Use Case für die Probefahrt

Person und Auto speichert das ViewModel direkt über das Repository, denn ein Write genügt. Eine Probefahrt braucht mehrere Schritte:

1. Alle Probefahrten des Autos lesen.
2. Den Abstand zur gewünschten Startzeit prüfen.
3. Erst dann schreiben.

`TDriveUcSave` hält diese Schritte zusammen. Ist das Auto belegt, liefert er eine `CarAlreadyBookedException` mit der nächsten freien Startzeit.

| Gebucht | Gewünscht | Ergebnis |
| --- | --- | --- |
| 15:00 | 14:29 | gespeichert |
| 15:00 | 14:30 bis 15:30 | abgelehnt, frei ab 15:31 |
| 15:00 | 15:31 | gespeichert |
| 15:00 und 15:31 | 15:10 | abgelehnt, frei ab 16:02 |

Der Use Case liefert einen `Instant`. Text und Zeitzone kommen erst im ViewModel dazu. Beim Ändern zählt die eigene Probefahrt nicht mit.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `AppDatabase` | Drei Tabellen, drei DAOs, zwei Converter |
| `StringListColumnConverter` | Speichert die Bildpfade eines Autos als JSON |
| `SeedDatabase`, `Seed` | Füllen eine neue Datenbank in der richtigen Reihenfolge |
| `PersonRepository`, `CarRepository`, `TDriveRepository` | Laden und schreiben einzelne Entities |
| `PersonReadModel`, `CarReadModel`, `TDriveReadModel` | Liefern Werte für Listen und Auswahl |
| `TDriveUcSave` | Prüft den Abstand und speichert die Probefahrt |
| `PersonViewModel`, `CarViewModel`, `TDriveViewModel` | Steuern die drei Editoren |
| `PeopleViewModel`, `CarsViewModel`, `TDrivesViewModel` | Beobachten die drei Listen und löschen |
| `SelectionField` | Auswahl mit Suche für Verkäufer, Fahrer und Auto |
| `AppNavigation` | Verbindet Tabs, ViewModels und Snackbar |

## Listen

Alle drei Listen arbeiten wie die [Liste in A5_01](../A5_01_PeopleRoom3/readme501_ger.md#liste). Ladeanzeige, Ladefehler und Retry zeigt der Screen. Wischen nach rechts öffnet den Editor. Tippen auf eine Karte öffnet nichts. Wischen nach links fragt vor dem Löschen nach. Unten lässt die Liste Platz frei, damit der FAB die letzte Zeile nicht verdeckt.

Eine Person mit Autos oder Probefahrten und ein Auto mit Probefahrten lassen sich nicht löschen. Room lehnt ab, und die Liste zeigt eine Meldung.

## Editoren

Modus, `allows()`, Save und Cancel funktionieren wie in [A5_01](../A5_01_PeopleRoom3/readme501_ger.md#editor). Jeder Editor hat aber einen eigenen Modus: `PersonEditorMode`, `CarEditorMode` und `TDriveEditorMode`. So trägt `LoadFailed` jeweils den passenden Fehlertyp. Das ist außerdem neu:

| Editor | Neu gegenüber A5_01 |
| --- | --- |
| Person | Button „Angebotene Fahrzeuge“ mit Bottom Sheet |
| Auto | Auswahl des Verkäufers, bis zu acht Bilder |
| Probefahrt | Auswahl von Fahrer und Auto, Startzeit, Use Case beim Speichern |

Save ist gesperrt, solange ein Pflichtfeld mit Text leer ist. Das sind Vor- und Nachname, Hersteller und Modell sowie die Startzeit. Verkäufer, Bild, Fahrer und Auto meldet der Validator beim Speichern.

**Auswahllisten:** Sie laden unabhängig vom Formular. Jede hat eine eigene Ladeanzeige, einen eigenen Fehler und einen eigenen Retry. Der Modus erlaubt `RetryPeople` und `RetryCars` deshalb immer. Ob es einen Ladefehler gibt, prüft das ViewModel.

**Mehrere Bilder:** Das erste Bild ist das Hauptbild. Der Import kopiert die Bilder nacheinander. Scheitert eines, bleiben die übrigen, und es erscheint eine Meldung. Ist nur noch ein Platz frei, öffnet die App den Picker für ein einzelnes Bild.

**Startzeit:** Room speichert einen `Instant`. Das Formular zeigt lokale Zeit als Text. Das Mapping rechnet um.

## Navigation

Jeder Tab hat einen eigenen Backstack.

| Lernziel | Beispiel |
| --- | --- |
| **Multiple Backstacks** | Personenliste scrollen, zu den Autos wechseln und zurück: Die Liste steht an derselben Stelle |
| **Verschachtelte Navigation** | Person ändern, eines ihrer Autos öffnen, zurück: Die ungespeicherten Eingaben sind noch da |

Ein Auto, das aus einer Person geöffnet wurde, liegt im Backstack der Personen. Back führt deshalb zur Person zurück und nicht zur Autoliste.

Die BottomNavigation steht nur auf den drei Listen. Einen Editor verlässt man über Save, Cancel oder Back.

**System Back** führt zuerst im gewählten Tab zurück, dann zu den Personen. Erst von dort verlässt man die App. Während des Speicherns passiert Folgendes:

- System Back kann den laufenden Write nicht abbrechen.
- Nach dem Speichern schließt sich der Editor.
- Die Erfolgsmeldung erscheint auf dem vorherigen Screen.
- Sie übersteht den Wechsel, weil der Zustand der Snackbar oberhalb der Entries liegt.

## Bewusst akzeptierte Einschränkungen

- **Eine Probefahrt hat keine Dauer.** Die App prüft nur den Abstand zwischen zwei Startzeiten. Eine Person kann zur selben Zeit zwei verschiedene Autos buchen.
- **Die Meldung nennt nur die nächste freie Zeit danach.** Ein früherer Termin kann ebenfalls frei sein.
- **Bilddateien bleiben liegen,** zum Beispiel nach Cancel oder nach dem Löschen eines Autos.
- **Ungespeicherte Eingaben gehen verloren,** wenn Android den Prozess beendet. Die Backstacks werden wiederhergestellt, die Formulare nicht.
- **Es gibt keine Migration.** Nach einer Änderung am Schema muss die App neu installiert werden.
- **Künstliche Wartezeiten** machen Laden und Speichern sichtbar. `AppTiming` legt sie fest, Unit-Tests setzen sie auf null.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Beziehungen, Fremdschlüssel, JOINs, Repository, Use Case, Formular und Auto umwandeln, Editoren für Auto und Probefahrt |
| `validation`-Pakete | Personen-Editor, Grenze der Namenslänge, Fehlerfälle, Cancellation, Retry, Grenze von acht Bildern, Listen, Beispieldaten, Navigation und State Restoration |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

Für den Einstieg eignen sich `UsedCarsRelationshipTest`, `ForeignKeyTest` und `TDriveUcSaveTest`. Die ersten beiden verwenden eine echte Room-Datenbank im Arbeitsspeicher. Der dritte braucht weder Android noch Room.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lehrmaterialien

Die Lehrmaterialien erklären das Thema über mehrere Projekte hinweg: [Room 3](../TeachingMaterials/05_Room3/README.md), [Koin](../TeachingMaterials/00_Grundlagen/Koin_ger.md) und [Testen](../TeachingMaterials/00_Grundlagen/Testing_ger.md).

## Lernpfad

1. Zeichnen Sie die drei Tabellen mit ihren Schlüsseln. Wo steht der Fremdschlüssel, und warum dort?
2. Vergleichen Sie `findByIdWithCars()` und `findWithTestDriveCars()`. Welche Frage beantwortet welche Abfrage?
3. Ersetzen Sie in `observeAllWithSeller()` den LEFT JOIN durch einen JOIN. Wann sehen Sie einen Unterschied?
4. Löschen Sie eine Person mit Autos. Verfolgen Sie den Fehler von Room bis zur Snackbar.
5. Buchen Sie dasselbe Auto zweimal im Abstand von zehn Minuten. Woher kommt die Uhrzeit in der Meldung?
6. Begründen Sie, warum die Probefahrt einen Use Case hat und das Auto nicht.
7. Ändern Sie eine Person, öffnen Sie eines ihrer Autos und gehen Sie zurück. Warum sind die Eingaben noch da?
8. Scrollen Sie zwei Listen und wechseln Sie die Tabs. Was bleibt erhalten, und wo liegt dieser Zustand?
9. Lesen Sie `ForeignKeyTest`. Welche Regeln der Tabelle oben prüft er?
