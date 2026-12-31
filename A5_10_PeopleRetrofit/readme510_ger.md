# A5_10_PeopleRetrofit

[English](readme510.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt speichert Personen und ihre Bilder auf einem Server. Es verwendet Retrofit und die `PeopleApi`. Oberfläche, Navigation und MVI sind dieselben wie in [A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501_ger.md). Wer beide Projekte vergleicht, sieht nur die Unterschiede zwischen Room und REST.

Shared stellt fertige Infrastruktur bereit: Retrofit, OkHttp, Json, Fehlerklassen für das Netzwerk, Bildspeicher, Picker, Effect-Versand, `resultOf` und Navigation.

Vorausgesetzt werden A5_01, Grundlagen von HTTP und JSON sowie Coroutines.

## Lernziele

- Sie können REST-Endpunkte als suspend-Funktionen mit Retrofit beschreiben.
- Sie können einen einmaligen Abruf von einem Flow aus Room unterscheiden.
- Sie können ein Bild als Multipart hochladen.
- Sie können begründen, warum der Upload vor dem Speichern der Person kommt.
- Sie können erklären, wann ein Use Case sinnvoll ist.
- Sie können HTTP-Fehler in ein `Result` und in einen passenden Text übersetzen.

## Unterschiede zu A5_01

| Thema | A5_01 mit Room | A5_10 mit REST |
| --- | --- | --- |
| Datenquelle | DAO | Webservice |
| Liste | Flow, Room meldet jede Änderung | Ein GET pro Abruf |
| Neu laden | Nicht nötig | Wenn die Liste aktiv wird und nach dem Löschen |
| Speichern | Ein Write, ohne Use Case | Upload und Person, koordiniert durch `PersonUcSave` |
| `imagePath` | Pfad einer lokalen Datei | Lokaler Pfad vor dem Speichern, danach URL des Servers |
| Fehler | Fester Text | Text passend zum Netzwerkfehler |
| Wartezeiten | Künstlich, damit Laden sichtbar wird | Keine |
| Beispieldaten | Beim Anlegen der Datenbank | Beim Start der App, falls der Server leer ist |

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `MainApplication` | Startet Koin und das Seeding |
| `MainActivity` | Wartet auf das Seeding und zeigt dann die Navigation |
| `IPersonWebservice` | Endpunkte für Personen |
| `IImageWebservice` | Endpunkt für den Bild-Upload |
| `PersonDto`, `ImageUrlDto` | JSON der API |
| `PersonRepository` | Lädt und schreibt einzelne Personen, ein Request pro Aufruf |
| `ImageRepository` | Lädt ein Bild hoch und liefert die URL |
| `PersonReadModel` | Lädt die Liste einmal pro Aufruf |
| `PersonUcSave` | Lädt ein neues Bild hoch und speichert danach die Person |
| `SeedApi`, `Seed` | Legen Beispieldaten auf einem leeren Server an |
| `PersonViewModel` | Steuert Laden, Eingabe, Bildimport, Save und Cancel |
| `PeopleViewModel` | Lädt die Liste und löscht nach einer Bestätigung |
| Adapter, Screens, `AppNavigation` | Wie in A5_01 |

## Vertrag mit der PeopleApi

Alle Pfade beginnen mit `/peopleapi/v1`.

| Anfrage | Zweck | Erfolg |
| --- | --- | --- |
| `GET /people` | Alle Personen, sortiert nach Nachname und Vorname | `200` |
| `GET /people/count` | Anzahl der Personen | `200` |
| `GET /people/{id}` | Eine Person | `200` |
| `POST /people` | Person anlegen | `201` |
| `PUT /people/{id}` | Person vollständig ersetzen | `200` |
| `DELETE /people/{id}` | Person löschen | `204` |
| `POST /images` | Bild hochladen, Multipart-Feld `file` | `201` mit `imageUrl` |
| `GET /images/{fileName}` | Bild laden | `200` |

Das Bild lädt Coil direkt über die URL. Deshalb fehlt `GET /images` in `IImageWebservice`.

PUT ersetzt die ganze Person. Auch ein unverändertes Bild gehört in den Request. Fehlt `imageUrl` oder ist der Wert `null`, hat die Person danach kein Bild. `Json` aus Shared lässt `null`-Werte weg. Für „kein Bild“ braucht die App deshalb keinen besonderen Code.

## Speichern mit Bild

`PersonUcSave` hält die Reihenfolge an einer Stelle fest:

1. Ein neues lokales Bild hochladen. Die API liefert eine URL.
2. Die Person mit dieser URL speichern.
3. Nach dem Erfolg die lokale Datei löschen.

| Fall | Requests |
| --- | --- |
| Neue Person mit Bild | `POST /images`, dann `POST /people` |
| Neues Bild für eine vorhandene Person | `POST /images`, dann `PUT /people/{id}` |
| Nur der Name ändert sich | `PUT` mit der bisherigen URL |
| Bild entfernen | `PUT` ohne `imageUrl` |

Scheitert der Upload, folgt kein Request für die Person. Der Server bleibt unverändert. Scheitert erst das Speichern der Person, bleibt das hochgeladene Bild ohne Verweis auf dem Server. In beiden Fällen bleiben Formular und lokale Datei erhalten, und der Nutzer kann erneut speichern.

In A5_01 genügt ein Aufruf des Repository. Hier gehören zwei Requests zusammen, und ihre Reihenfolge ist wichtig. Deshalb gibt es einen Use Case.

## Liste

Der `PeopleAdapter` sendet `Read`, sobald die Liste aktiv wird. Das gilt beim Start und nach der Rückkehr aus dem Editor. Nach dem Löschen lädt das ViewModel die Liste selbst neu.

Ein neuer Abruf bricht den laufenden ab. Beim Neuladen bleibt die bisherige Liste sichtbar und behält ihre Scrollposition. Nur bei leerer Liste erscheint die große Ladeanzeige. Ein Ladefehler steht im UiState. „Erneut versuchen“ startet einen neuen Abruf.

Änderungen durch ein anderes Gerät sieht die App erst beim nächsten Abruf.

Ladeanzeige, Ladefehler und Retry zeigt der `PeopleScreen` wie in A5_01. Während eines Abrufs ist „Erneut versuchen“ gesperrt und zeigt einen kleinen Spinner. Der Fehlertext bleibt dabei stehen.

**Öffnen:** Wischen nach rechts öffnet den Editor. Tippen auf eine Karte öffnet nichts. **Löschen:** Wischen nach links fragt in der Snackbar nach. Erst die Aktion sendet `DELETE`.

## Fehler

| Ergebnis | Bedeutung |
| --- | --- |
| `Result.success(person)` | Der Server hat die Person geliefert |
| `Result.success(null)` | Der Server kennt diese ID nicht (HTTP 404) |
| `Result.failure(…)` | Die Anfrage ist gescheitert |

`resultOf` fängt die Exception ab. Der `NetworkExceptionMapper` ordnet sie ein, zum Beispiel als Timeout oder als HTTP-Fehler mit Statuscode. `userMessageOr` wählt daraus den Text für die Oberfläche. Eine `CancellationException` läuft immer weiter.

## Editor und Navigation

`EditorMode`, Intents, Effects, Adapter, Screen und `AppNavigation` stimmen mit A5_01 überein. Die Erklärungen dazu stehen in der [Anleitung zu A5_01](../A5_01_PeopleRoom3/readme501_ger.md). Während `Saving` laufen hier Upload und Speichern. Beides gehört für den Nutzer zu einem Vorgang.

## Starten

**1. PeopleApi starten.** Sie ist ein eigenes Projekt. Im Ordner `PeopleApi`:

```bash
dotnet run --project PeopleApi/PeopleApi.csproj
curl http://127.0.0.1:5081/peopleapi/v1/people/count
```

**2. Verbindung wählen.** `Globals.baseUrl` legt die Adresse fest.

| Gerät | `baseUrl` | Vorbereitung |
| --- | --- | --- |
| Emulator | `http://127.0.0.1:5081/` | `adb reverse tcp:5081 tcp:5081` |
| Handy im WLAN | `http://<IP des Rechners>:5081/` | Port 5081 in der Firewall des Rechners freigeben |

Nach einem Neustart des Emulators muss `adb reverse` erneut laufen. Das Manifest erlaubt für dieses Lehrbeispiel HTTP ohne Verschlüsselung.

**3. App starten.** Ist der Server leer, legt die App 26 Beispielpersonen an. Das dauert beim ersten Start einige Sekunden. So lange erscheint eine Ladeanzeige.

Für einen neuen Anfang stoppen Sie die API. Löschen Sie dann `PeopleApi.db` samt den Dateien `-wal` und `-shm` sowie den Ordner `App_Data/images`.

**Requests mitlesen:** Der Filter `package:mine tag:OkHttp` in Logcat zeigt Methode, URL, Status und Größe. Für JSON stellen Sie in Shared das Level vorübergehend auf `BODY`. Dann erscheinen bei einem Upload auch die Bilddaten.

## Bewusst akzeptierte Einschränkungen

- **Bilder ohne Verweis bleiben auf dem Server.** Das gilt nach dem Ersetzen oder Entfernen eines Bildes, nach dem Löschen einer Person und nach einem gescheiterten Speichern. Eine echte Anwendung müsste sie aufräumen.
- **Lokale Dateien nach Cancel bleiben liegen.** Nur ein erfolgreiches Speichern löscht die hochgeladene Datei.
- **Ein Abbruch kann unklar enden.** Bricht die Verbindung beim Speichern ab, kann der Server die Person schon gespeichert haben. Die Liste zeigt nach dem nächsten Abruf den tatsächlichen Stand.
- **Ein abgebrochenes Seeding wird nicht fortgesetzt.** Danach ist der Server nicht mehr leer.
- **Große Bilder und andere Formate:** Die API akzeptiert JPEG, PNG und WebP bis 20 MiB. Alles andere lehnt sie mit HTTP 400 ab.
- **Meldung bei gestoppter API:** Mit `adb reverse` erscheint „Netzwerkanfrage fehlgeschlagen“ statt „Server nicht erreichbar“. Der Emulator kann sich verbinden, bekommt aber keine Antwort.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Formular, `PersonUcSave`, Editor, Liste, Compose, Bildimport und Navigation |
| `validation`-Pakete | Mapping, Löschfrage auf Deutsch und Englisch, Grenze der Namenslänge, Ladeanzeige und Retry im `PeopleScreen`, Reihenfolge und Fehler beim Speichern, Cancellation, Seeding, Netzwerkmeldungen, Navigation und State Restoration |
| `WebserviceContractTest` | Prüft mit einem MockWebServer, welche Requests die App wirklich sendet |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

Kein Test braucht die laufende API. Stoppen Sie die API trotzdem vor den Android-Tests. Diese starten die App und damit auch das Seeding.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Lernpfad

1. Vergleichen Sie `IPersonDao` aus A5_01 mit `IPersonWebservice`.
2. Vergleichen Sie `PersonReadModel` in beiden Projekten. Was fehlt hier, und wer übernimmt es?
3. Verfolgen Sie ein neues Bild vom Picker über `PersonUcSave` bis zur URL in der Liste.
4. Sagen Sie für jeden Fall in „Speichern mit Bild“ die Requests voraus. Prüfen Sie Ihre Antwort in Logcat.
5. Stoppen Sie die API und speichern Sie. Erklären Sie, was erhalten bleibt.
6. Erklären Sie, warum A5_01 keinen Use Case braucht und A5_10 einen.
7. Ändern Sie eine Person in `People.http` der PeopleApi. Wann sieht die App die Änderung?

Weitere Erklärungen stehen in den [Lehrmaterialien zu Retrofit](../TeachingMaterials/05_Retrofit/README.md) und im [Vergleich von Room und Retrofit](../TeachingMaterials/11_ArchitectureComparison/RoomVsRetrofit.md).
