# A5_10_PeopleRetrofit

[English](readme510.md) | Deutsch

## Zielsetzung und Voraussetzungen

**A5_10 führt [A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501_ger.md) mit einer anderen Datenquelle fort.** Personenliste, Formular, Navigation, Bildauswahl, Use Cases und die Schnittstelle `IPersonRepository` bleiben vertraut. A5_01 implementiert sie mit einer lokalen Room-Datenbank und einem DAO; A5_10 verwendet Retrofit-Aufrufe an eine entfernte `PeopleApi`. Im Mittelpunkt steht die Grenze zwischen Domain-Logik und HTTP, nicht eine zweite Room-Datenbank.

Vorausgesetzt werden Repository und Dependency Injection aus A5_01, Kotlin-Coroutines/`Flow` sowie Grundlagen von JSON und HTTP-Methoden.

## Lernziele

Nach der Bearbeitung können Studierende:

- GET, POST, PUT und DELETE mit `@Path` und `@Body` in einer Retrofit-Schnittstelle abbilden.
- Das JSON-Transportmodell `PersonDto` durch Mapping-Funktionen von der Domain-Entity `Person` trennen.
- Erklären, warum eine einzelne HTTP-Antwort den beobachtbaren Room-`Flow` nicht direkt ersetzt.
- Nachvollziehen, wie Koin die gemeinsame Retrofit-/OkHttp-Infrastruktur, `IPersonWebservice` und `PersonRepository` verbindet.
- Eine lokale Bilddatei von dem in der `PeopleApi` gespeicherten Pfad-String unterscheiden.
- Coroutine-Cancellation erhalten und Netzwerkfehler vor dem ViewModel übersetzen.

## Von Room zur Web-API

| A5_01 | A5_10 |
| --- | --- |
| `IPersonDao` fragt die lokale Room-Tabelle ab. | `IPersonWebservice` sendet Anfragen an `PeopleApi`. |
| Room liefert nach Tabellenänderungen erneut `Flow<List<PersonDto>>`. | GET liefert einen Server-Snapshot. `PersonRepository` hält die zuletzt bekannte Liste in einem `MutableStateFlow` im Arbeitsspeicher. |
| Room-Annotationen beschreiben das Persistenzmodell. | `@Serializable` beschreibt das JSON-Transportmodell; Retrofit-Annotationen den HTTP-Vertrag. |

`domain.repositories.IPersonRepository` bietet `findById()`, `create()`, `update()` und `remove()` an. Die Listen-UI beobachtet `IPersonReadModel.observeListItems()` mit unveränderlichen `PersonListItem`-Projektionen. `data.readmodels.PersonReadModel` projiziert ausschließlich den vorhandenen `observeAll()`-Strom des konkreten Repositorys, ohne eigene HTTP-Requests oder zusätzlichen Zustand. Beim Beobachten lädt das Repository die Liste vom Server. Nach erfolgreichem Anlegen, Ändern oder Löschen passt es den Zustand im Arbeitsspeicher an, damit aktive UI-Collector die Änderung erhalten. Dieser Zustand ist weder eine Offline-Datenbank noch ein dauerhafter Cache. Technische Fehler werden über `NetworkExceptionMapper` übersetzt; `CancellationException` wird weitergegeben.

`IPersonWebservice` nutzt `peopleapi/v1/people` für Liste, Anzahl und Anlegen; `peopleapi/v1/people/{id}` adressiert eine Person. `PersonDto.imageUrl` wird zu und von `Person.imagePath` gemappt.

Das separate C#-Projekt `PeopleApi` stellt folgenden ausschließlich JSON-basierten OpenAPI-v1-Vertrag bereit:

| Methode und Pfad | Zweck | Erfolgsstatus |
| --- | --- | --- |
| `GET /peopleapi/v1/people` | Alle Personen liefern | `200` |
| `GET /peopleapi/v1/people/count` | Anzahl der Personen liefern | `200` |
| `GET /peopleapi/v1/people/{id}` | Eine Person anhand ihrer UUID liefern | `200` |
| `POST /peopleapi/v1/people` | Eine Person aus JSON anlegen | `201` |
| `PUT /peopleapi/v1/people/{id}` | Bearbeitbare Felder per JSON ersetzen | `200` |
| `DELETE /peopleapi/v1/people/{id}` | Eine Person löschen | `204` |

Die ID im Pfad ist eine UUID. Das JSON-`PersonDto` enthält `id`, `firstName`, `lastName`, `email`, `phone` und das nullable Feld `imageUrl`. Bei Fehlern kann die API `ProblemDetails` liefern, etwa bei ungültigen Eingaben (`400`), fehlenden Personen (`404`), Konflikten beim Anlegen (`409`) oder Serverfehlern (`500`). `imageUrl` wird nur als String gespeichert; die API bietet keinen Endpunkt für das Übertragen oder Ausliefern von Bilddateien.

## Bildgrenze in A5_10

Bilder aus Galerie oder Kamera und für Seed-Daten erzeugte Bilder bleiben Dateien im privaten Android-App-Speicher (`people510`). Die JSON-Anfrage enthält **nur ihren lokalen Pfad als nullable `imageUrl`-String**. Die `PeopleApi` speichert diesen String; sie erhält keine Bilddaten und bietet in diesem Modul keinen Bild-Upload- oder Bild-Löschendpunkt. Ein Pfad von einem Gerät ist daher keine auf andere Clients übertragbare Bild-URL.

Die Create-/Update-Use-Cases übernehmen die lokale Bildbearbeitung erst nach erfolgreicher Personenanfrage. Beim Löschen wird zuerst der Serverdatensatz entfernt; die lokale Datei wird danach bestmöglich aufgeräumt. `SeedApi` fragt `countAll()` ab und legt Beispieldaten nur bei leerer API an. Die lokal erzeugten Bildpfade werden über denselben JSON-Personenendpunkt gesendet.

## Request- und Ressourcengrenzen

Jede neue Collection von `observeAll()` führt zunächst einen Listen-GET aus und beobachtet danach den gemeinsamen Repository-Snapshot. Das ReadModel projiziert nur diesen Strom. Erfolgreiche Schreiboperationen aktualisieren den Snapshot ohne zusätzlichen Listen-GET. Polling und Server-Push gibt es nicht; Änderungen anderer Clients benötigen erneutes Laden, etwa durch Retry. Retry wartet auf das Ende des bisherigen Collectors.

Die Adapter trennen lebenszyklusbezogene State-Collection und Effect-Verarbeitung. System-Back fordert Cancel an; der Toolbar-Pfeil fordert bei verfügbarem Formular Save an. Erst der Closing-Effect löst die Navigation aus. Der Navigation-Host hält die gemeinsame Snackbar. Nur die Action der Löschbestätigung sendet ConfirmRemove; Verwerfen erhält die Person.

HTTP-Persistierung und lokaler Bild-Commit sind getrennte Schritte. Save erhält die ausgewählte lokale Datei; beim Commit können überholte Originale aufgeräumt werden. Gewöhnliche Cleanup-Fehler werden protokolliert, Cancellation wird weitergegeben. Der Server speichert einen Pfad-String und kann die private Datei anderen Geräten nicht bereitstellen. Seeding und Listenladen laufen unabhängig; der initiale Listen-GET wartet nicht garantiert auf das Seeding.

## Ausführen und prüfen

Starte das separate C#-Projekt `PeopleApi` auf dem Rechner mit der Bind-Adresse **`0.0.0.0:5080`**. `0.0.0.0` bezeichnet, worauf der Server lauscht; diese Adresse gehört nicht in den Android-Client. Prüfe die API am Rechner mit `curl http://127.0.0.1:5080/peopleapi/v1/people/count`.

### Android Virtual Device (AVD)

Leite den Port des Emulators mit ADB zum Rechner weiter:

```bash
adb reverse tcp:5080 tcp:5080
```

Belasse `Globals.baseUrl` bei `http://127.0.0.1:5080/`. Durch `adb reverse` erreicht diese Adresse die API auf dem Rechner. Nach einem Neustart oder erneuten Verbinden des Emulators muss die Weiterleitung gegebenenfalls erneut eingerichtet werden.

### Testhandy im selben WLAN

Ermittle die **LAN-IP-Adresse des Rechners** in diesem WLAN, zum Beispiel `192.168.1.25`. Ändere `Globals.baseUrl` zu `http://192.168.1.25:5080/` und baue und installiere die App erneut. `127.0.0.1` auf dem Handy bezeichnet das Handy selbst, nicht den Rechner. Für diesen WLAN-Zugriff ist kein `adb reverse` nötig. Erlaube eingehende Verbindungen auf TCP-Port 5080 in der Rechner-Firewall und prüfe, ob das WLAN Geräte voneinander isoliert; bei Verbindungsproblemen kann die URL im Handy-Browser getestet werden. Ersetze die Beispiel-IP durch die tatsächliche Adresse.

Das Manifest erlaubt den für dieses Lehrbeispiel verwendeten HTTP-Verkehr. Öffne diesen Ordner als eigenständiges Android-Studio-Projekt oder führe hier den Wrapper aus:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest # Gerät oder Emulator erforderlich
```

Die lokalen Tests prüfen DTO-Mapping, Use Cases, Navigation, ViewModel-Verhalten, Bildbearbeitung sowie erfolgreiches und fehlgeschlagenes Löschen im Repository mit Fakes; sie benötigen keine laufende API. Die instrumentierten Tests prüfen Swipe, Create/Save/Cancel-Navigation, System-Back, Snackbar-Position und den echten Import einer lokalen Galerie-Bilddatei. Bei einem Netzwerkfehler prüfe, ob der Dienst läuft und ob die AVD-Weiterleitung oder die in der App eingetragene Rechner-LAN-IP zur gewählten Variante passt.

## Effect-Verarbeitung

Der EffectDispatcher aus Shared löst einfache Meldungsressourcen auf und versendet die vorhandenen Person- und People-Effects. launchShowError und launchEmit starten Versand aus Intents; showError, showMessage und emit bleiben in den laufenden Retrofit-/Bildoperationen. Erfolgsnachricht und Rücknavigation bleiben sequenziell. `userMessageOr(fallback, stringProvider)` lokalisiert Netzwerkfehler zentral in Shared/UI; andere Fehler verwenden den fachlichen Fallback. Persistente Ladefehler werden einmal protokolliert und erzeugen keinen zusätzlichen Error-Effect. Retry wartet mit `cancelAndJoin()` auf den bisherigen Listen-Collector. Die Save-Sperre wird auch bei Cancellation des Versands zurückgesetzt. Text und Action-Label der Löschbestätigung bleiben im ViewModel.

## Gemeinsame UI-Architektur und lokale Bild-Sessions

A5_01 ist die Referenz für lokale Bilder; A5_11 liefert die Retrofit-Projektion und ViewModels. A5_10 verwendet dieselben `PersonForm`-, Mapping-, Validator-, Intent-, Effect-, Busy- und Navigationsverträge. Rohwerte einschließlich des Zwischenzustands „Anna “ bleiben bis Save unverändert. Save normalisiert eine Kopie vor der Validierung, übernimmt sie in den Formularzustand und persistiert diesen unveränderlichen Snapshot.

Koin erzeugt pro Editor genau eine `IImageEdit`-Session für `ImageEditDelegate` und beide Save-Use-Cases. Unterschiedliche Editoren teilen keine ausstehenden Bilder. `PersonUiState.isSaving` ist das einzige Save-Flag; Bildbearbeitung besitzt einen eigenen sichtbaren Busy-Zustand. Guards verhindern konkurrierende Save-/Cancel-/Bildoperationen und räumen verspätete Kameraergebnisse auf. Akzeptiertes Cancel verwirft ausstehende Dateien. Fehlgeschlagene Persistierung hält das neue Bild für Retry oder Cancel bereit und erhält das Original.

Create und Update speichern zuerst die Person und committen danach die lokale Bild-Session. Die neue lokale Datei bleibt nach Erfolg bestehen; sie ist **keine** temporäre Upload-Datei. Delete erhält nur die ID, lädt die aktuelle Entität, löscht den Serverdatensatz und räumt anschließend dessen aktuellen lokalen Bildpfad auf. HTTP 404 bei `findById()` bleibt `Result.success(null)`.

| Verantwortung | A5_01 | A5_10 | A5_11 |
| --- | --- | --- | --- |
| Sachdaten | Room/DAO | Retrofit JSON | Retrofit JSON |
| Listenprojektion | Room-Abfrageprojektion | Repository-Snapshot-Projektion | Repository-Snapshot-Projektion |
| Bildpersistierung | Lokale App-Dateien | Lokale App-Dateien | Serverseitige Bild-Endpunkte |
| Bildabschluss bei Save | Lokaler Commit | Lokaler Commit | Upload und temporäres Cleanup |
| Form, Listen-State, Retry, Effects | Gemeinsame Architektur | Gemeinsame Architektur | Gemeinsame Architektur |

Die Tests prüfen zusätzlich Normalisierung und Doppelnamen-Präfixe, Projektion ohne wiederholte GETs, fehlgeschlagene Schreiboperationen ohne Snapshot-Änderung, ID-basiertes Löschen mit aktuellem Bildpfad, unveränderliche Save-Eingaben, konkurrierende Operationen, Cancellation, Retry ohne überlappende Collector, Koin-Session-Isolation sowie lokalisierte Fehler mit einmaligem Logging. Unit- und instrumentierte UI-Tests verwenden kontrollierte Abhängigkeiten und benötigen keine laufende PeopleApi.

## Vorgeschlagener Lernpfad

1. `IPersonDao` aus A5_01 mit `IPersonWebservice` vergleichen. Jede Repository-Operation einer HTTP-Methode und einem Endpunkt zuordnen.
2. Eine `Person` über `toPersonDto()`, die JSON-Anfrage, die Antwort und `toPerson()` verfolgen.
3. Einen Namen ändern und die Serverantwort bis zum `MutableStateFlow` des Repositorys und zur sichtbaren Liste verfolgen.
4. Ein Bild auswählen und bestimmen, wem die Datei gehört und was der Server tatsächlich speichert. Erklären, warum der Pfad nur im Speicherbereich dieses Clients nutzbar ist.
5. Die API trennen und untersuchen, wie `NetworkExceptionMapper` und die UI den Fehler behandeln, ohne Coroutine-Cancellation zu verändern.
