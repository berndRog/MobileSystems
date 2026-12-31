# A5_13_UsedCarsRetrofit

[English](readme513.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt verbindet zwei bekannte Projekte. Oberfläche, drei Editoren und Navigation stammen aus [A5_02_UsedCarsRoom3](../A5_02_UsedCarsRoom3/readme502_ger.md). Datenzugriff über HTTP, Bild-Upload und Neuladen der Listen stammen aus [A5_10_PeopleRetrofit](../A5_10_PeopleRetrofit/readme510_ger.md). Statt Room speichert die `UsedCarsApi` Personen, Autos und Probefahrten.

Neu sind nur drei Themen:

1. **Mehrere Bilder hochladen**, dann das Auto mit allen URLs speichern.
2. **Fertige Listen vom Server.** In A5_02 verbindet das SQL im DAO die Tabellen. Hier erledigt das der Server. Jede Liste braucht genau einen Request.
3. **Eine fachliche Regel prüft der Server.** Ist ein Auto schon gebucht, lehnt er ab. Die App versteht die Ablehnung und nennt die nächste freie Zeit.

Vorausgesetzt werden A5_02 und A5_10.

## Lernziele

- Sie können mehrere Bilder der Reihe nach hochladen und danach einen Datensatz mit allen URLs speichern.
- Sie können begründen, warum ein JOIN auf den Server gehört und nicht in die App.
- Sie können eine fachliche Ablehnung des Servers in eine Exception der Domain übersetzen.
- Sie können entscheiden, welche Regel die App und welche der Server prüft.

## Unterschiede zu A5_02 und A5_10

| Thema | A5_02 mit Room | A5_13 mit REST |
| --- | --- | --- |
| Datenquelle | DAOs und eine Datenbank | Webservices und die `UsedCarsApi` |
| Listen | Flow mit JOIN im DAO | Ein Request auf fertige Zeilen vom Server |
| Neu laden | Room meldet jede Änderung | Wenn die Liste aktiv wird und nach dem Löschen |
| Auto speichern | Ein Write | Bilder hochladen, dann das Auto, koordiniert durch `CarUcSave` |
| 30 Minuten zwischen Probefahrten | `TDriveUcSave` in der App | Nur der Server |
| Beginn in der Zukunft | Keine Prüfung | Nur der Server |
| Löschen mit Bezügen | Room lehnt ab (`RESTRICT`) | Der Server lehnt mit HTTP 409 ab |
| Beispieldaten | Beim Anlegen der Datenbank | Beim Start der App, falls der Server leer ist |

Gegenüber A5_10 kommen Autos und Probefahrten dazu. Personen funktionieren wie dort.

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `IPersonWebservice`, `ICarWebservice`, `ITDriveWebservice`, `IImageWebservice` | Endpunkte der API |
| DTOs in `data/remote/dtos` | JSON der API |
| `PersonRepository`, `CarRepository`, `TDriveRepository` | Lesen und schreiben einzelne Datensätze, ein Request pro Aufruf |
| `ImageRepository` | Lädt ein Bild hoch und liefert die URL |
| `PersonReadModel`, `CarReadModel`, `TDriveReadModel` | Laden Listen und Auswahllisten, ein Request pro Aufruf |
| `PersonUcSave`, `CarUcSave` | Laden neue Bilder hoch und speichern danach den Datensatz |
| `SeedApi`, `Seed` | Legen Beispieldaten auf einem leeren Server an |
| ViewModels, Adapter, Screens, `AppNavigation` | Wie in A5_02, dazu Neuladen und Netzwerkfehler wie in A5_10 |

## Vertrag mit der UsedCarsApi

Alle Pfade beginnen mit `/usedcarsapi/v1`.

| Anfrage | Zweck | Erfolg | Fachlicher Fehler |
| --- | --- | --- | --- |
| `POST /images` | Bild hochladen, Multipart-Feld `file` | `201` mit `imageUrl` | `400` bei falschem Format |
| `GET /people`, `/people/{id}` | Personen | `200` | |
| `GET /people/count` | Anzahl für das Seeding | `200` | |
| `GET /people/{id}/cars` | Autos eines Verkäufers | `200` | |
| `POST /people`, `PUT /people/{id}` | Person speichern | `201`, `200` | |
| `DELETE /people/{id}` | Person löschen | `204` | `409` `person.has_relations` |
| `GET /cars`, `/cars/{id}` | Autos | `200` | |
| `GET /cars/list-items` | Fertige Zeilen der Autoliste | `200` | |
| `POST /cars`, `PUT /cars/{id}` | Auto speichern | `201`, `200` | |
| `DELETE /cars/{id}` | Auto löschen | `204` | `409` `car.has_test_drives` |
| `GET /tdrives/{id}` | Eine Probefahrt | `200` | |
| `GET /tdrives/list-items` | Fertige Zeilen der Probefahrten | `200` | |
| `POST /tdrives`, `PUT /tdrives/{id}` | Probefahrt speichern | `201`, `200` | `400` `tdrive.start_in_past`, `409` `tdrive.car_booked` mit `freeFrom` |
| `DELETE /tdrives/{id}` | Probefahrt löschen | `204` | |

PUT ersetzt den ganzen Datensatz. Die App sendet deshalb immer alle Bild-URLs mit, auch unveränderte. Die Reihenfolge von `imageUrls` bleibt erhalten, die erste URL ist das Hauptbild.

Fehler kommen als `application/problem+json` mit dem Feld `code`. Die Startzeit einer Probefahrt ist eine UTC-Zeit mit `Z`.

## Auto mit mehreren Bildern speichern

Die Liste der Bilder im Formular enthält zwei Arten von Einträgen: URLs vom Server und Pfade neuer lokaler Dateien. `CarUcSave` geht so vor:

1. Lokale Bilder der Reihe nach hochladen. URLs bleiben, wie sie sind.
2. Das Auto mit allen URLs in der ursprünglichen Reihenfolge speichern.
3. Nach dem Erfolg die lokalen Dateien löschen.

Scheitert ein Upload, folgt kein Request für das Auto. Formular und lokale Dateien bleiben erhalten. Ein neuer Versuch lädt alle lokalen Bilder erneut hoch. Schon hochgeladene Bilder bleiben dann ungenutzt auf dem Server.

## Listen vom Server

Die Autoliste zeigt Auto, Hauptbild und Verkäufer. Die Liste der Probefahrten zeigt die Namen von Fahrer und Auto. Die Werte stammen aus mehreren Tabellen.

Die App könnte alle Autos und alle Personen laden und selbst verbinden. Dann würde sie vollständige Bestände übertragen, nur um eine Liste zu zeigen. Der Server hat die Daten und kennt die Beziehungen. Er liefert unter `list-items` genau die Zeilen der Liste. Das `CarReadModel` sendet dafür einen einzigen Request.

Wie in A5_10 lädt eine Liste neu, sobald sie aktiv wird, und nach dem Löschen. Beim Neuladen bleibt die bisherige Liste stehen. Nach einem Ladefehler bleibt die Meldung auch während „Erneut versuchen“ sichtbar. Erst ein erfolgreicher Abruf ersetzt sie durch die Liste.

Ladeanzeige, Ladefehler und Retry zeigt in allen drei Tabs der Screen, wie in A5_02. Die große Ladeanzeige erscheint nur bei leerer Liste. Während eines Abrufs ist „Erneut versuchen“ gesperrt und zeigt einen kleinen Spinner. Wischen nach rechts öffnet den Editor, Tippen auf eine Karte öffnet nichts. Wischen nach links fragt in der Snackbar nach. Erst die Aktion sendet `DELETE`.

## Regeln, die der Server prüft

Zwischen den Startzeiten zweier Probefahrten desselben Autos liegen mehr als 30 Minuten. In A5_02 prüft das der Use Case `TDriveUcSave` in der App. Bei REST kennt die App nur ihren eigenen Stand. Ein anderes Gerät kann inzwischen gebucht haben. Deshalb prüft hier nur der Server.

Lehnt der Server ab, antwortet er mit HTTP 409:

```json
{ "status": 409, "code": "tdrive.car_booked", "freeFrom": "2026-10-20T15:31:00Z" }
```

`TDriveRepository` erkennt diesen Fall am `code` und wirft eine `CarAlreadyBookedException`. Das `TDriveViewModel` zeigt sie wie in A5_02: „Das Fahrzeug ist zu dieser Zeit schon gebucht. Es ist frei ab …“. Andere Fehler mit 409, etwa eine doppelte ID, bleiben gewöhnliche Fehler.

Die zweite Regel: Eine geplante Probefahrt beginnt in der Zukunft. Maßgeblich ist die Uhr des Servers, sie gilt für alle Geräte. Beim Ändern prüft der Server das nur, wenn sich der Beginn ändert. So lässt sich eine vergangene Fahrt noch abschließen. Abgeschlossene Probefahrten dürfen in der Vergangenheit liegen.

Verstößt eine Probefahrt dagegen, antwortet der Server mit HTTP 400 und dem code `tdrive.start_in_past`. `TDriveRepository` wirft dann eine `StartInPastException`. Das `TDriveViewModel` zeigt „Der Beginn muss in der Zukunft liegen.“. Damit die Vorgabe gleich passt, ist eine neue Probefahrt mit der nächsten vollen Stunde vorbelegt (`nextFullHour`).

Auch beim Löschen entscheidet der Server. Hat eine Person Autos oder Probefahrten, oder ein Auto Probefahrten, lehnt er mit 409 ab. Die App prüft das nicht vorher. Sie zeigt eine passende Meldung.

## Editoren und Navigation

Die drei Editoren mit ihren eigenen Modi, die Tabs mit eigenen Backstacks und das Öffnen eines Autos aus der Person stimmen mit A5_02 überein. Die Erklärungen dazu stehen in der [Anleitung zu A5_02](../A5_02_UsedCarsRoom3/readme502_ger.md). Neu ist nur, dass während `Saving` Uploads und Requests laufen.

## Starten

**1. UsedCarsApi starten.** Sie ist ein eigenes Projekt. Im Ordner `UsedCars`:

```bash
dotnet run --project UsedCarsApi --launch-profile http
curl http://127.0.0.1:5082/usedcarsapi/v1/people/count
```

Erwartet ist die Zeile `Now listening on: http://0.0.0.0:5082`.

**2. Verbindung wählen.** `Globals.baseUrl` legt die Adresse fest.

| Gerät | `baseUrl` | Vorbereitung |
| --- | --- | --- |
| Emulator oder Handy am USB-Kabel | `http://127.0.0.1:5082/` | `adb reverse tcp:5082 tcp:5082` |
| Handy im WLAN | `http://<IP des Rechners>:5082/` | Port 5082 in der Firewall des Rechners freigeben |

**3. App starten.** Ist der Server leer, legt die App Beispieldaten an: 26 Personen, 7 Autos mit Bildern und 3 Probefahrten. Die Probefahrten liegen relativ zum heutigen Tag: zwei geplante morgen und übermorgen, eine abgeschlossene gestern. Das dauert beim ersten Start einige Sekunden.

Der Web-Client im Ordner `UsedCars` kann dieselben Beispieldaten anlegen. Beide Apps zeigen dann denselben Bestand.

Für einen neuen Anfang stoppen Sie die API und löschen `UsedCarsApi.db` samt den Dateien `-wal` und `-shm` sowie den Ordner `App_Data/images`.

## Bewusst akzeptierte Einschränkungen

- **Bilder ohne Verweis bleiben auf dem Server**, etwa nach einem gescheiterten Speichern oder dem Entfernen eines Bildes.
- **Ein abgebrochenes Seeding wird nicht fortgesetzt.** Danach ist der Server nicht mehr leer.
- **Änderungen anderer Geräte** sieht die App erst beim nächsten Abruf.
- **Zwei gleichzeitige Buchungen** desselben Autos kann der Server in seltenen Fällen beide annehmen. Für das Lehrprojekt genügt die einfache Prüfung.
- **Meldung bei gestoppter API:** Mit `adb reverse` erscheint „Netzwerkanfrage fehlgeschlagen“ statt „Server nicht erreichbar“. Das Gerät erreicht die Weiterleitung, bekommt aber keine Antwort. Wer stattdessen die Weiterleitung mit `adb reverse --remove tcp:5082` entfernt, sieht den Fehler erst nach einem Neustart der App. OkHttp verwendet offene Verbindungen weiter.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | `CarUcSave`, ReadModels mit einem Request, `TDriveRepository` mit 400 und 409, Editoren für Person, Auto und Probefahrt |
| `validation`-Pakete | Personen wie in A5_10, Listen-Screens mit Ladeanzeige und Retry, Mapping, Namenslänge, Netzwerkfehler, Seeding, Navigation und State Restoration |
| `WebserviceContractTest` | Prüft mit festgelegten Antworten, welche Requests die App wirklich sendet |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

Kein Test braucht die laufende API. Die Android-Tests starten die App ohne Seeding.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Vergleichen Sie das `CarReadModel` mit dem aus A5_02. Wo steht hier der JOIN?
2. Verfolgen Sie ein neues Auto mit zwei lokalen Bildern und einer URL vom Server durch `CarUcSave`. Welche Requests entstehen, in welcher Reihenfolge?
3. Stoppen Sie die API und speichern Sie ein Auto mit neuem Bild. Was bleibt erhalten?
4. Buchen Sie dasselbe Auto um 15:00 und um 15:10. Lesen Sie die Antwort des Servers in Logcat mit (`package:mine tag:OkHttp`).
5. Erklären Sie, warum `TDriveUcSave` aus A5_02 hier fehlt.
6. Ändern Sie eine Person im Web-Client. Wann sieht die Android-App die Änderung?

Weitere Erklärungen stehen in den [Lehrmaterialien zu Retrofit](../TeachingMaterials/05_Retrofit/README.md) und im [Vergleich von Room und Retrofit](../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md).
