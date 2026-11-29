# A5_13_UsedCars

[English](readme513.md) | Deutsch

## Zielsetzung

A5_13 verwendet dieselbe UI-Architektur und dieselben Domain-Verträge wie
[A5_02_UsedCarsRoom3](../A5_02_UsedCarsRoom3/readme502_ger.md). Retrofit und die bestehende UsedCarsApi ersetzen Room;
persistierte Personen- und Fahrzeugbilder gehören dem Server.
[A5_11_PeopleImagesRetrofit](../A5_11_PeopleImagesRetrofit/readme511_ger.md) liefert die Referenz für Uploads,
temporäres Dateicleanup und lokalisierte Netzwerkfehler.

## Beziehungen und Datenquelle

| Konzept | A5_02 (Room) | A5_13 (Retrofit) |
| --- | --- | --- |
| Personen, Autos, Probefahrten | Drei Entities, DAOs und eine `AppDatabase` | Drei serialisierbare DTOs, Retrofit-Webservices und Repositories |
| Verkäufer → Autos (1:N) | Fremdschlüssel `CarDto.personId`; Room-Abfragen und JOINs | `CarDto.personId` im JSON; `GET usedcarsapi/v1/people/{id}/cars` liefert die Autos eines Verkäufers |
| Person ↔ Auto über Probefahrt (m:n) | Zuordnungstabelle `TDriveDto` und JOINs | `TDriveDto` überträgt `personId` und `carId` in API-Anfragen und -Antworten |
| Beobachtung | Room meldet Änderungen der Datenbank | Repositories laden über HTTP neu und veröffentlichen den letzten Stand per `MutableStateFlow` |

Der **Verkäufer** eines Autos und die **teilnehmende Person** einer Probefahrt haben unterschiedliche Rollen. Eine Person kann mehrere Autos verkaufen und zugleich Autos anderer Personen probefahren. `TDriveDto` enthält zusätzlich `id`, `start: Instant` und `isCompleted`; `start` wird als ISO-8601-String serialisiert. Anders als die nullable Verkäuferspalte in A5_02 ist `CarDto.personId` in A5_13 ein erforderlicher `String`. Rooms Fremdschlüssel, Unique-Indizes und JOINs werden nicht mehr im Android-Client ausgeführt; die Datenintegrität auf API-Seite hängt vom Server ab.


## Formulare und Verantwortlichkeiten

PersonForm, CarForm (unter `ui/cars/input_detail/comp`) und TDriveForm halten rohe, gegebenenfalls unvollständige Eingaben.
Handler erhalten Leerzeichen einschließlich des Zwischenzustands `"Anna "`. Save normalisiert eine Kopie, übernimmt sie
in den UiState, validiert sie und konvertiert erst danach in eine Domain-Entität. Preise bleiben bis zur Validierung Text:
Leer bedeutet null; negative Werte und Integer-Überlauf werden abgewiesen. Datum/Uhrzeit verwenden `dd.MM.yyyy HH:mm`,
die lokale Zeitzone und Instant. Der REST-Instant-Serializer bleibt in Data.
TDrive besitzt erforderliche Fahrer- und Fahrzeug-IDs; nullable Auswahlwerte gehören ausschließlich in die Form.

Repositories kapseln JSON, Multipart und Image-Endpunkte. Die Person-/Car-Create-/Update-Use-Cases koordinieren Persistierung,
temporäres Cleanup und Session-Commit. Delete-Use-Cases erhalten eine ID und laden den aktuellen Datensatz.
Der Client führt keine Kaskadenlöschung ein und bildet nicht vorsorglich sämtliche Serverregeln nach.

## Snapshots, Refresh und ReadModels

Jedes konkrete Repository hält genau einen Bestands-StateFlow. ReadModels speichern keinen zweiten Bestand.

- PersonReadModel liefert PersonListItem und PersonSelectItem.
- CarReadModel kombiniert Fahrzeug- und Personen-Snapshot für Verkäufernamen (LEFT JOIN), liefert CarSelectItem
  und verwendet den vorhandenen Verkäufer-Endpunkt bedarfsweise für SellerCarItem.
- TDriveReadModel kombiniert Probefahrt-, Personen- und Fahrzeug-Snapshot. Tatsächlich fehlende Pflichtreferenzen ergeben einen Fehler.
- combine wartet auf die initialen Ergebnisse aller erforderlichen Quellen. Compose führt keine JOINs oder GETs pro Listenzeile aus.
- Ein lokaler Mutex serialisiert HTTP-Aufrufe und Snapshot-Änderungen je Repository. Ein verspäteter GET kann keinen neueren
  Schreibzustand überschreiben. Unterschiedliche Repositories laden weiterhin unabhängig.
- Eine Versuchszählung lässt gleichzeitige Ladeaufrufe dasselbe Ergebnis einschließlich Fehler teilen. Weitere Projektionen
  verwenden erfolgreich geladene Bestände. Eine neue Collection nach einem Ladefehler wiederholt nur diese Quelle.
- Explizites `refresh()` lädt einen bereits gefüllten Snapshot neu. Fehler werden zurückgegeben, ohne die letzte Liste zu ersetzen.
  Ein anschließend erfolgreiches Einzel-Schreiben verdrängt deshalb keine anderen bekannten Datensätze.

Diese bewusst einfache, projektspezifische Koordination hat einen Preis: Ein Schreibaufruf kann auf einen laufenden GET desselben
Repositorys warten. Sie ist kein Offline-Cache; Änderungen anderer Clients werden erst durch Refresh sichtbar.

## REST-Verträge

Das gemeinsame networkModule bleibt unverändert. Alle Repositories verwenden NetworkExceptionMapper, erhalten klassifizierte
Exceptions, HTTP-Status und Ursache und reichen CancellationException weiter. HTTP 404 bei findById bleibt Result.success(null).
Serialisierungsfehler bleiben unverändert und erhalten an der UI-Grenze den fachlichen Fallback.

Die separate C#-`UsedCarsApi` stellt folgenden OpenAPI-v1-Vertrag bereit. Alle Pfade beginnen mit `/usedcarsapi/v1`:

| Ressourcenpfad | Methoden und Ergebnisse |
| --- | --- |
| `/people` | `GET` alle (`200`), `POST` JSON-Person (`201`) |
| `/people/count` | `GET` Anzahl (`200`) |
| `/people/{id}` | `GET` eine (`200`), `PUT` JSON-Änderung (`200`), `DELETE` (`204`) |
| `/people/{id}/cars` | `GET` Autos dieses Verkäufers (`200`) |
| `/people/{id}/test-drive-cars` | `GET` über Probefahrten zugeordnete Autos (`200`) |
| `/people/{id}/image` | `POST` Multipart-Feld `file` zum Hochladen oder Ersetzen (`200`), `DELETE` Bild (`200`) |
| `/cars` | `GET` alle (`200`), `POST` JSON-Auto (`201`) |
| `/cars/count` | `GET` Anzahl (`200`) |
| `/cars/{id}` | `GET` eines (`200`), `PUT` JSON-Änderung (`200`), `DELETE` (`204`) |
| `/cars/{id}/images` | `POST` ein Multipart-Feld `file` hochladen (`200`) |
| `/cars/{id}/images/{fileName}` | `DELETE` ein Autobild (`200`) |
| `/tdrives` | `GET` alle (`200`), `POST` JSON-Probefahrt (`201`) |
| `/tdrives/count` | `GET` Anzahl (`200`) |
| `/tdrives/{id}` | `GET` eine (`200`), `PUT` JSON-Änderung (`200`), `DELETE` (`204`) |
| `/images/{fileName}` | `GET` gespeicherte Bilddaten (`200`; `404` falls nicht vorhanden) |

Die IDs im Pfad sind UUIDs. Die API-DTOs enthalten `PersonDto` mit einem nullable `imageUrl`, `CarDto` mit einer nullable Liste `imageUrls` und der Verkäufer-ID `personId` sowie `TDriveDto` mit Teilnehmer-`personId`, `carId`, `start` als Datum/Uhrzeit-String und `isCompleted`. Das Android-`CarDto` verlangt `personId` und stellt fehlende Bildlisten als leer dar. Beim JSON-Create einer Person wird ein mitgesendetes `imageUrl` ignoriert; JSON-Update erhält die vorhandene URL. Bilder werden über getrennte Endpunkte geändert. Ungültige Personenbild-Uploads können `400`, fehlende Personen oder Bilder `404` und Konflikte beim Anlegen einer Person `409` liefern; wo im Vertrag vorgesehen, enthalten Fehlerantworten `ProblemDetails`.

Der Server bietet außerdem `/people/{id}/test-drive-cars` an. Die aktuellen Android-Retrofit-Schnittstellen deklarieren die Verkäufer-Auto-Route, aber nicht diese Probefahrt-Auto-Route. Der Bild-Download-Endpunkt wird ebenfalls über zurückgegebene Bild-URLs statt einer eigenen Retrofit-Methode genutzt.


## Bilder und Beispieldaten

Eine Person hat ein Serverbild (`PersonDto.imageUrl`), ein Auto kann mehrere haben (`CarDto.imageUrls`). `imagePath` beziehungsweise `imagePaths` in den Domain-Entities können vorübergehend lokale Picker- oder Seed-Pfade enthalten; nach dem Upload enthalten sie Server-URLs. JSON-Anfragen und Bildübertragung sind getrennte Schritte:

- `POST /people/{id}/image` lädt ein Personenbild hoch; `DELETE /people/{id}/image` entfernt es.
- `POST /cars/{id}/images` lädt ein Autobild hoch; `DELETE /cars/{id}/images/{fileName}` entfernt eines.
- `PersonRepository` und `CarRepository` laden lokale Bilder nach dem JSON-Create hoch. Schlägt ein Upload fehl, versuchen sie, die neu angelegte Ressource zu löschen. Beim Auto-Update bleiben übernommene Server-URLs erhalten, entfernte Bilder werden gelöscht und neue lokale Dateien hochgeladen.

Diese Abläufe aus mehreren HTTP-Anfragen sind keine atomaren Transaktionen. `SeedApi` startet nur, wenn alle drei API-Sammlungen leer sind. Es legt zuerst Personen, dann Autos und anschließend Probefahrten an, lädt Bilder separat hoch und entfernt lokale temporäre Dateien nach Erfolg. Bei einem Fehler versucht es, Probefahrten, Autos und Personen in umgekehrter Reihenfolge wieder zu löschen.

Die zurückgegebenen Bild-URLs von Personen und Autos müssen vom Android-Gerät aus erreichbar sein. Eine erreichbare JSON-API reicht nicht aus, wenn die Bild-URLs eine unzugängliche Host-Adresse enthalten.


## Editor-Sessions, Effects und Retry

Koin bindet Repository-Port und ReadModels an denselben konkreten Singleton. Der Projektionsdispatcher ist injizierbar.
Jede PersonViewModel-/CarViewModel-Instanz erhält eine isolierte IImageEdit-Session für ImageEditDelegate und beide Save-Use-Cases.
Person verwendet REPLACE/1, Car APPEND mit dem vorhandenen Bildlimit. Die URL-geschützte App-Factory wird nach imageStorageModule geladen.

HTTP(S)-Referenzen gelangen nie in lokale Löschoperationen. Lokale Upload-Dateien werden erst nach vollständigem Erfolg der
Repository-Operation entfernt. Fehlgeschlagene Persistierung erhält sie für Retry oder Cancel. Kameraergebnisse während Save
oder Schließen werden über den Shared-Delegate abgewiesen. Picker bleiben bei Busy-/Fehlerdarstellung zusammengesetzt.

Alle sechs ViewModels besitzen persistente Ladefehler und Retry. Detailfehler unterscheiden NotFound und Failed; Auswahlquellen
besitzen eigene Lade-/Fehlerfelder und Retry-Intents. Erfolgreiche Daten und bearbeitete Formulare bleiben bei Fehlern anderer Quellen
erhalten. Retry wartet mit cancelAndJoin auf den bisherigen Collector. Gültige vorhandene Auswahl-IDs führen nicht zu einer pauschalen Save-Sperre.

Persistente Fehler werden durch userMessageOr aus Shared/UI lokalisiert und einmal mit ursprünglichem Throwable protokolliert,
ohne zusätzlichen Error-Effect. Save-/Delete-/Bildfehler verwenden EffectDispatcher. Erfolgsmeldung und Navigation bleiben sequenziell.
UiState besitzt isSaving und isEditingImages; Closing-Guards koordinieren Save, Cancel und verspätete Ergebnisse.
System-Back durchläuft den geschützten Cancel-Pfad. Die serialisierten Navigationsschlüssel bleiben erhalten.
Ein navigationweiter SnackbarHost hält Abstand zu Bottom-Bar, Tastatur und Listen-FABs.

## Ausführen und testen

Starte die separate C#-`UsedCarsApi` auf dem Rechner mit der Bind-Adresse **`0.0.0.0:5082`**. `0.0.0.0` beschreibt, worauf der Server lauscht; diese Adresse gehört nicht in den Android-Client. Prüfe die API am Rechner mit `curl http://127.0.0.1:5082/usedcarsapi/v1/people/count`.

### Android Virtual Device (AVD)

Leite den Port des Emulators mit ADB zum Rechner weiter:

```bash
adb reverse tcp:5082 tcp:5082
```

Belasse `Globals.baseUrl` bei `http://127.0.0.1:5082/`. Durch `adb reverse` erreicht diese Adresse die API auf dem Rechner. Nach einem Neustart oder erneuten Verbinden des Emulators muss die Weiterleitung gegebenenfalls erneut eingerichtet werden.

### Testhandy im selben WLAN

Ermittle die **LAN-IP-Adresse des Rechners** in diesem WLAN, zum Beispiel `192.168.1.25`. Ändere `Globals.baseUrl` zu `http://192.168.1.25:5082/` und baue und installiere die App erneut. `127.0.0.1` auf dem Handy bezeichnet das Handy selbst. Für diesen WLAN-Zugriff ist kein `adb reverse` nötig. Erlaube eingehende Verbindungen auf TCP-Port 5082 in der Rechner-Firewall und prüfe, ob das WLAN Geräte voneinander isoliert. Ersetze die Beispiel-IP durch die tatsächliche Adresse. Auch zurückgegebene `imageUrl` und `imageUrls` müssen eine vom Handy erreichbare Host-Adresse verwenden.

Das Manifest erlaubt HTTP für dieses Lehrbeispiel. Im Projektordner:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Lokale Unit-Tests prüfen DTO-Mapping, `Instant`-Serialisierung, Bildverhalten und Löschzustand der Repositories, Laden und Sortieren der Testfahrten sowie ausgewählte ViewModels. Sie verwenden bei Bedarf Fake-Webservices und benötigen keine laufende API. Für die Nutzung der App muss die API laufen; AVD-Weiterleitung oder die in der App eingetragene Rechner-LAN-IP müssen zur gewählten Variante passen.


## Regressionstests

Unit-Tests prüfen Formulare, rohe Doppelnamen, Preisgrenzen, Zeitkonvertierung, Save-Snapshots, Session-Isolation,
URL-Schutz, Upload-Cleanup, Mehrfachbilder, persistente Ladefehler, unabhängige Retries und Cancellation.
Repository-/ReadModel-Tests zählen Requests, halten GETs durch kontrollierte Gates zurück, prüfen Bestanderhaltung nach
Refresh-Fehlern und abgeleitete Namen nach Schreiboperationen. Vorhandene HTTP-, Image-Endpunkt-, Mapping- und Serializer-Tests bleiben erhalten.

Instrumentierte Tests prüfen echte Ressourcen, lokalen JPEG-Import mit Cleanup, Listen-Retry, Auswahlfelder,
Save-/Back-Koordination, Navigation und Snackbar-Position. Der Effect-Integrationstest prüft Ladefehler im UiState.
Automatisierte Tests benötigen keine laufende API.

## Referenzbefunde und zurückgestelltes WP6

A5_02 bleibt unverändert. Seine Fahrzeug-Löschressource erwartet zwei Argumente, obwohl das ViewModel nur displayName übergibt.
Sein Verkäuferfahrzeug-Fehlerpfad setzt einen persistenten Fehler und erzeugt zusätzlich einen Error-Effect.
Diese Inkonsistenzen werden ausschließlich in A5_13 vermieden. Der deutschen Personenbestätigung fehlt außerdem ein Leerzeichen
vor dem Verb; dieser Text wurde nicht übernommen.
Detail-/Auswahl-Callbacks in A5_13 erhalten Closing-Prüfungen, die in der Referenz nicht durchgängig vorhanden sind.

WP6 bleibt separat: vorhandener Create-Rollback, Kompensation teilweise erfolgreicher Updates/Uploads, Cancellation während
dieser Mehrfachrequests, unbeachtete Rollback-Antworten und Seed-Rollback bleiben unverändert.
Ein fehlgeschlagener Mehrfachrequest kann den Server bereits verändert haben, während der veröffentlichte Snapshot noch älter ist.
Snapshot-Serialisierung ersetzt keine Servertransaktion.

## Didaktik und Lernziele

1. Gemeinsame Forms, Projektionsverträge und ViewModels mit A5_02 vergleichen.
2. Den einzigen Repository-Snapshot bis zu Listen- und Auswahlprojektionen verfolgen und initiale/Retry-Requests zählen.
3. JSON, Upload, Server-URL, temporäres Cleanup und Session-Commit unterscheiden.
4. Room-JOINs und Constraints mit kombinierten REST-Snapshots und serverseitiger Integrität vergleichen.
5. UI-Cancellation-Safety von den erst in WP6 behandelten Kompensationsgarantien trennen.
