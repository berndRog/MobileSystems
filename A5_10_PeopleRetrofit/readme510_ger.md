# A5_10_PeopleRetrofit

[English](readme510.md) | Deutsch

## Zielsetzung und Voraussetzungen

**A5_10 führt [A5_01_PeopleRoom3](../A5_01_PeopleRoom3/readme501_ger.md) mit einer Web-API und serverseitiger Bildverwaltung fort.** UI, Use Cases und die Schnittstelle `IPersonRepository` bleiben vertraut. Personendaten werden als JSON übertragen; eigene Endpunkte der `PeopleImagesApi` übernehmen Bild-Upload und Bildlöschung. Der Server speichert das Bild und liefert seine URL zurück.

Vorausgesetzt werden Repository und Dependency Injection aus A5_01, Kotlin-Coroutines/Flow, Grundlagen von HTTP und JSON sowie die lokale Bildbearbeitung aus A5_01.

## Lernziele

Nach der Bearbeitung können Studierende:

- Erklären, warum ein lokaler Gerätepfad keine dauerhaft nutzbare Bildressource für andere Clients ist.
- JSON-Anfragen für Personendaten von Multipart-Uploads und Bildlöschung trennen.
- Einen temporären lokalen Bildpfad von einer HTTP(S)-URL eines Serverbilds unterscheiden.
- Create-, Update- und Delete-Abläufe über Client-Dateien und Serverressourcen verfolgen.
- Rollback nach einer fehlgeschlagenen zweiten Anfrage erklären und lokale Dateien erst nach Erfolg aufräumen.
- Bildverhalten im Repository und in Use Cases ohne laufenden Server testen.

## Personendaten und beobachtbarer Zustand

In A5_10 nutzt `IPersonWebservice` Retrofit für GET, POST, PUT und DELETE auf `peopleapi/v1/people`. `PersonDto` bildet den JSON-Vertrag auf die Domain-Entity `Person` ab. Die UI verwendet `IPersonRepository` für Einzelabrufe und Schreiboperationen sowie `IPersonReadModel` für Listenprojektionen. Anders als Room liefert ein HTTP-GET einen einzelnen Snapshot. `PersonReadModel` lädt ihn in den gemeinsamen `PersonSnapshotStore` im Arbeitsspeicher; erfolgreiche Repository-Operationen aktualisieren denselben Store. Er ist kein Offline-Speicher.

Koin stellt die projektspezifische Schnittstelle `IPersonWebservice` und das Repository bereit. `Shared` liefert Retrofit, OkHttp, JSON-Konvertierung und `NetworkExceptionMapper`. Netzwerkfehler werden in Ergebnisse für die Domain übersetzt; Coroutine-Cancellation wird weitergegeben.

Das separate C#-Projekt `PeopleImages` stellt den OpenAPI-v1-Vertrag der `PeopleImagesApi` bereit:

| Methode und Pfad | Zweck | Erfolgsstatus |
| --- | --- | --- |
| `GET /peopleapi/v1/people` | Alle Personen liefern | `200` |
| `GET /peopleapi/v1/people/count` | Anzahl der Personen liefern | `200` |
| `GET /peopleapi/v1/people/{id}` | Eine Person anhand ihrer UUID liefern | `200` |
| `POST /peopleapi/v1/people` | Eine Person aus JSON anlegen | `201` |
| `PUT /peopleapi/v1/people/{id}` | Bearbeitbare Felder per JSON ändern | `200` |
| `DELETE /peopleapi/v1/people/{id}` | Eine Person löschen | `204` |
| `POST /peopleapi/v1/people/{id}/image` | Ein Bild als Multipart-Feld `file` hochladen oder ersetzen | `200` |
| `DELETE /peopleapi/v1/people/{id}/image` | Das Bild einer Person entfernen | `200` |
| `GET /peopleapi/v1/images/{fileName}` | Gespeicherte Bilddaten herunterladen | `200` |

Die ID im Pfad ist eine UUID. Das JSON-`PersonDto` verlangt nicht leere Werte für `firstName` und `lastName`; `email`, `phone` und `imageUrl` dürfen null sein. JSON-Create ignoriert ein mitgesendetes `imageUrl`; JSON-Update erhält die vorhandene Server-Bild-URL. Ein Upload kann bei leerer, zu großer oder nicht unterstützter Datei mit `400` scheitern; fehlende Personen oder Bilder führen zu `404`. Weitere ungültige Eingaben oder Konflikte beim Anlegen können `400` oder `409` mit `ProblemDetails` als Fehlerantwort ergeben.

## Bildlebenszyklus in A5_10

Person und Bild sind getrennte Serverressourcen. `IPersonWebservice` ergänzt `POST peopleapi/v1/people/{id}/image` mit einem Multipart-Part namens `file` und `DELETE peopleapi/v1/people/{id}/image`. Beide Bildoperationen liefern ein aktualisiertes `PersonDto`. Der Server verwaltet `imageUrl`; Create- und Update-JSON-Anfragen setzen diesen Wert nicht direkt. Beim Mapping landet die zurückgegebene URL in `Person.imagePath`. Dieselbe Domain-Eigenschaft kann daher vor dem Upload vorübergehend einen lokalen Pfad und danach eine Server-URL enthalten.

Der Bild-Download-Endpunkt steht nicht in `IPersonWebservice`: Die App zeigt die zurückgegebene URL über ihren Bildlader an. Diese URL muss vom Android-Gerät aus erreichbar sein, nicht nur vom Rechner mit der API.

| Operation | Ablauf |
| --- | --- |
| Anlegen mit Bild | Person per JSON anlegen, danach die ausgewählte lokale Datei hochladen. Bei fehlgeschlagenem Upload versucht das Repository, die neu angelegte Person zu löschen. Die lokale Datei bleibt für einen erneuten Versuch erhalten. |
| Ändern mit neuem lokalem Bild | Personendaten per JSON ändern, danach die Ersatzdatei hochladen. Die lokale temporäre Datei erst nach vollständigem Erfolg entfernen. |
| Ändern mit vorhandener Server-URL | Personendaten ändern; das Serverbild beibehalten, ohne die URL als Datei hochzuladen. |
| Ändern ohne Bild | Personendaten ändern, danach den Bild-Löschendpunkt aufrufen. |
| Person löschen | Die Person auf dem Server löschen; das gespeicherte Bild gehört dem Server. Nur eine ausnahmsweise noch lokale temporäre Datei wird auf Android aufgeräumt. |

`ImageRequestPart` prüft, ob die lokale Datei existiert, bestimmt den Medientyp und erzeugt den Multipart-Part. HTTP(S)-URLs werden abgewiesen. `PersonUcCreate` und `PersonUcUpdate` löschen eine temporäre Picker-Datei erst nach Erfolg; bei einem Fehler bleibt sie für einen erneuten Versuch bestehen. Die Schritte bestehen aus unabhängigen HTTP-Anfragen. Ein fehlgeschlagenes Update kann deshalb einen erneuten Versuch erfordern und ist keine atomare Transaktion.

`SeedApi` prüft zuerst `countAll()`. Bei leerer API legt es Beispielpersonen per JSON an und lädt ihre erzeugten Bilder getrennt hoch. Nach Erfolg aller Anfragen löscht es die lokalen Seed-Dateien. Bei einem Fehler versucht es, die in diesem Seed-Lauf angelegten Personen wieder zu entfernen.

## Collections, Sessions und Teilfehler

Jede neue Collection von `observeListItems()` führt im `PersonReadModel` einen initialen Listen-GET aus. Das ReadModel ersetzt den gemeinsamen Store-Snapshot, beobachtet dessen StateFlow und projiziert ihn auf seinem injizierten Dispatcher in `PersonListItem`-Werte. Erfolgreiche Repository-Operationen veröffentlichen ihr Serverergebnis über denselben Store ohne weiteren Listen-GET. Polling und Server-Push gibt es nicht. Retry wartet auf den bisherigen Collector und startet eine neue Collection.

Koin stellt Repository und ReadModel denselben `PersonSnapshotStore` bereit. Pro Editor erhalten Delegate und beide Save-Use-Cases dieselbe Bildsession. A5_10 umhüllt deren Dateispeicher, damit HTTP(S)-URLs niemals lokal gelöscht werden. Importierte Dateien sind lokaler Transportzustand. Nach erfolgreichen Serveroperationen versucht der Use Case die Bereinigung und committet die Session. Gewöhnliche Cleanup-Fehler werden protokolliert; Cancellation wird weitergegeben.

Create-Rollback ist bestmöglich: Er nutzt den aktuellen Coroutine-Kontext. Cancellation oder ein fehlgeschlagenes DELETE können die neue Person auf dem Server zurücklassen. Seed-Rollback hat dieselbe Abbruchgrenze und prüft nicht erfolgreiche DELETE-Statuscodes nicht gesondert. Ein positiver Count verhindert dann erneutes automatisches Seeding. Update besitzt keinen kompensierenden Rollback: JSON-Felder können bereits gespeichert sein, wenn Upload oder Bildlöschung scheitern. Der Snapshot ändert sich erst nach vollständigem Erfolg und kann deshalb vom teilweise geänderten Serverbestand abweichen. Diese Requests bilden keine atomare Transaktion.

`findById()` behandelt HTTP 404 als erfolgreiches Fehlen. Andere Netzwerkfehler behalten über `NetworkExceptionMapper` Ursache und HTTP-Status. `userMessageOr` löst Benutzertexte aus Shared-Ressourcen auf. Persistente Ladefehler bleiben im UiState und werden dort protokolliert; einmalige Fehler laufen über EffectDispatcher. Cancellation wird weitergegeben statt angezeigt.

System-Back fordert Cancel an; der Toolbar-Pfeil fordert bei verfügbarem Formular Save an. Erst der Closing-Effect nach der Verarbeitung löst Navigation aus. Nur die Action der Löschbestätigung sendet ConfirmRemove; Verwerfen löscht keine Person. State-Collection und Effect-Verarbeitung besitzen getrennte Lebenszyklen.

AppNavigation besitzt den gemeinsamen SnackbarHostState und SnackbarController mit einem CoroutineScope oberhalb von NavDisplay. Der in AppNavigation definierte EntryProvider reicht den Zustand an beide Adapter weiter. Jeder Adapter besitzt sein Screen-Scaffold mit TopAppBar, SnackbarHost und bei People dem FAB-Slot. Der Controller reiht Meldungen ein; der aktive Adapter stellt sie dar. Screens bleiben zustandslos und kennen weder Navigation noch Snackbar-Verwaltung.

Der Provider liest das aktuelle Backstack-Ende erst im komponierten Entry und vergleicht den vollständigen Key-Wert einschließlich personId und entryId über NavigationState.isActive. Das bleibt reaktiv, auch wenn der Provider erhalten bleibt und während einer Transition mehrere Einträge komponiert sind. Verschiedene Editor-Keys werden unterschieden; wiederhergestellte wertgleiche Keys bezeichnen denselben Navigation-3-Content. Nur der aktive Eintrag komponiert einen SnackbarHost. Predictive Back behält den bisherigen Besitzer bis zum tatsächlichen Pop; ein Gestenabbruch ändert ihn nicht.

Material 3s SnackbarHost startet den vollständigen Timeout der aktuellen Meldung beim Eintritt eines neuen Hosts erneut. Hostwechsel können ihre Anzeigedauer daher verlängern. Das wird hier akzeptiert: Meldung, Action-Continuation und wartende Nachrichten bleiben im gemeinsamen State. Eine eigene Restzeitberechnung oder Nachrichtenqueue ist nicht erforderlich.

PeopleAdapter überlässt den Abstand zwischen FAB und Snackbar dem Scaffold. PersonAdapter verwendet imePadding am gesamten Scaffold, damit Snackbar und scrollbares Formular oberhalb der Tastatur bleiben. Beide verwenden die Standard-Insets der TopAppBar, wenden innerPadding einmal an und konsumieren es. AppNavigation enthält weder Scaffold noch FAB-Größen, IME-Arithmetik oder manuelle Snackbar-Abstände. Ein Scaffold ist ein Layout-Container und keine Architekturgrenze. Diese UI-Struktur entspricht A5_01; Retrofit, Snapshot-Updates und die Verwaltung von Serverbildern bleiben davon unabhängig.

```text
AppNavigation: NavigationState + Navigator + gemeinsamer Snackbar-State/Controller
└─ AppNavDisplay → NavDisplay + Entry-Decorators
   ├─ PeopleAdapter: Scaffold → TopAppBar, aktiver SnackbarHost, FAB, Content
   └─ PersonAdapter: Scaffold + IME → TopAppBar, aktiver SnackbarHost, Content/Overlay
```

## Gemeinsamer Navigationsstandard

A5_10 folgt der Ein-Backstack-Referenz aus A5_01. **Navigationstechnik ist quellcodeidentisch; anwendungsspezifische Navigation folgt derselben Architektur.** Die REST-Persistenz wird nicht durch Room ersetzt.

```text
ui/navigation/
├── NavigationState.kt
├── Navigator.kt
├── NavigationKeys.kt
├── BackStackOperations.kt
├── NavigationAnimations.kt
├── PopReason.kt
└── comp/
    ├── AppNavigation.kt
    └── AppNavDisplay.kt
```

| Gruppe | Dateien und Verantwortung |
| --- | --- |
| Anwendungsspezifische Navigation | NavigationKeys definiert PeopleKey und PersonKey; AppNavigation ordnet Entries fachlichen ViewModels/Adaptern zu und verbindet Callbacks sowie Snackbar-Verarbeitung |
| Navigationstechnik | NavigationState, Navigator, AppNavDisplay, BackStackOperations, NavigationAnimations und PopReason werden unverändert aus A5_01 übernommen |

Die sechs technischen Dateien enthalten identische Imports, Kommentare und Didaktikblöcke. Keys und Verdrahtung bleiben Teil der Anwendung, auch bei ähnlichem Aufbau wie A5_01. AppNavigationState, TopLevelKey und die ungenutzte AppBottomNavigation entfallen. A5_10 besitzt weder Tab-Auswahl noch Owner-Parameter, Ein-Element-Stack-Map, RememberNavKey, NavigationEntries oder separate AppNavEntryProvider-Datei.

AppNavigation erzeugt rememberNavigationState() und den zugehörigen Navigator intern mit remember, ohne öffentliche Testzustandsparameter. NavigationState besitzt einen rememberNavBackStack(PeopleKey), flüchtigen PopReason und eine stabile, unveränderbare lebende öffentliche Stack-Ansicht. Snapshot-Zugriffe bleiben darüber reaktiv. Eine ausgewählte Destination oder ein numerischer Index muss nicht restauriert werden.

PersonKey enthält nur personId für den fachlichen Einzelabruf und entryId für einen konkreten Besuch. Anlegen und erneutes Bearbeiten erhalten neue Besuchsidentitäten; serialisierte wertgleiche Keys bezeichnen weiterhin denselben restaurierten Besuch. Weder Response-DTO noch Serverbild, Formularzustand oder ViewModel wird im Key gespeichert. Das Entfernen des künstlichen Top-Level-Interfaces erhält konkrete Root-Klasse und Detailserialisierung.

Navigator prüft den auslösenden Key beim Callback-Aufruf gegen das aktuelle Stack-Ende. Verdeckte oder entfernte Entries, alte Besuche und doppelte Wünsche eines nicht mehr aktiven Entries werden abgewiesen. Nur ein akzeptierter Pop verändert PopReason. System Back delegiert mit CANCEL an navigateBack; an der alleinigen Wurzel liefert es false, ohne Stack oder Grund zu ändern. BackStackOperations erhält Root-Schutz und vorhandenen Logging-Tag. Navigation selbst führt keine REST- oder Bildsession-Operationen aus.

AppNavDisplay erhält lesenden Backstack, Provider und ausdrücklichen Back-Callback. NavDisplay erzeugt intern dekorierte Entries mit den dauerhaft erhaltenen SaveableStateHolder- und ViewModelStore-Decorators. Eine Entry-Listen-Zusammensetzung ist nicht erforderlich. Die Animationsdauer stammt weiterhin aus AppTiming. An der Einzelwurzel kann der interne Handler deaktiviert sein und Android normales Activity-Back übernehmen; auch false im Callback erlaubt das Beenden der Activity.

PeopleViewModel bleibt oberhalb der Ziele und erhält ReadModel-Beobachtung und gemeinsamen Snapshot über Editorbesuche hinweg. PersonViewModel entsteht innerhalb seines dekorierten Entries mit parametersOf(key.personId). Verdeckte Besuche behalten ihre Stores; gepoppte Besuche geben sie nach Ende der Darstellung frei. Ein erneuter Besuch derselben Person erhält ein frisches ViewModel. Koin, PersonSnapshotStore, ReadModel, Repository und Use Cases bleiben unverändert.

Das vorhandene Feature steuert das Closing. Toolbar-Back fordert bei benutzbarem Formular Save an, bei Ladefehler Cancel. Editor-System-Back sendet weiterhin über NavigationBackHandler PersonIntent.Cancel einschließlich Discard und Busy-Guards. Erfolgreiches Save schließt REST-/Serverbild-/Session-Verarbeitung vor dem Closing-Effect ab; fehlgeschlagenes Save bleibt im Editor. Ein Predictive-Back-Abbruch fordert kein abgeschlossenes Closing an.

Adapter und Screens behalten lokale Scaffolds, FAB, IME-Verarbeitung, Insets, Padding, Overlays, Picker-Handler und Tags. Gemeinsamer Snackbar-Zustand und Controller-Scope bleiben oberhalb der Ziele. Aktivität wird im Entry-Inhalt reaktiv gelesen; nur der aktive Entry komponiert einen Host, auch während überlappender Transitionen. Aktuelle Meldung, Queue und ursprüngliche Action-Callbacks überleben Navigation. Beim Hostwechsel startet der akzeptierte Timeout neu. Löschen bleibt eine Bestätigung vor dem Entfernen; nur deren Action sendet ConfirmRemove.

NavigationStateTest, NavigatorTest und BackStackOperationsTest entsprechen unverändert der technischen Referenz. NavigationRestorationTest verwendet StateRestorationTester mit produktiver Factory und vollständiger Besuchshistorie; dies ist kein vollständiger Process-Death-Test. AppNavDisplayTest prüft tatsächliche Decorator-/Store-Lebensdauer, verdeckten Zustand, Scrollposition, Pop-Freigabe und neue Besuche. Die bisherigen kombinierten Zustandstests werden durch Zustands-/Operationstests ersetzt; überholte Tab-/Index-/Icon-Erwartungen entfallen mit der entfernten Abstraktion. NavigationKeysTest behält Root-Serialisierung sowie unabhängige und restaurierte Besuchsprüfungen. Bestehende Feature-Tests bleiben unverändert.

AppNavigationTest behält seine bestehenden Assertions und isolierten A5_10-Datenports. Sein technischer Provider-Harness verwendet produktiven Zustand, Navigator und AppNavDisplay, ohne Zustand in AppNavigation zu injizieren. Zusätzliche Fälle prüfen alte Closing-Effects und fehlgeschlagenes Save mit anschließend erfolgreichem Retry im selben Editor. Weder Room-Fake noch Live-API-Abhängigkeit wird ergänzt.

Der Lernpfad lautet Keys → NavigationState → Navigator → AppNavigation → AppNavDisplay, danach folgen Saveable State und Entry-Lebensdauer. Mehr-Stack-Projekte ergänzen Auswahl, Owner-Prüfungen, unabhängig erhaltene Historien, Entry-Zusammensetzung und BottomNavigation erst bei Bedarf. Shared-Auslagerung bleibt eine Folgeaufgabe: Die technischen Dateien hängen weiterhin von PeopleKey dieser Anwendung sowie AppTiming und Koin-Verdrahtung ab. Hier entstehen keine Root-/Timing-Abstraktionen.

Es gelten drei Leerzeichen, mehrzeilige Deklarationen ab zwei Parametern, Trailing Commas, hilfreiche Named Arguments, englische Erläuterungen und deutsche Didaktikblöcke.

## Ausführen und prüfen

Starte das separate C#-Projekt `PeopleImages` auf dem Rechner mit der Bind-Adresse **`0.0.0.0:5081`**. `0.0.0.0` beschreibt, worauf der Server lauscht; diese Adresse gehört nicht in den Android-Client. Prüfe die API am Rechner mit `curl http://127.0.0.1:5081/peopleapi/v1/people/count`.

### Android Virtual Device (AVD)

Leite den Port des Emulators mit ADB zum Rechner weiter:

```bash
adb reverse tcp:5081 tcp:5081
```

Belasse `Globals.baseUrl` bei `http://127.0.0.1:5081/`. Durch `adb reverse` erreicht diese Adresse die API auf dem Rechner. Nach einem Neustart oder erneuten Verbinden des Emulators muss die Weiterleitung gegebenenfalls erneut eingerichtet werden.

### Testhandy im selben WLAN

Ermittle die **LAN-IP-Adresse des Rechners** in diesem WLAN, zum Beispiel `192.168.1.25`. Ändere `Globals.baseUrl` zu `http://192.168.1.25:5081/` und baue und installiere die App erneut. `127.0.0.1` auf dem Handy bezeichnet das Handy selbst. Für diesen WLAN-Zugriff ist kein `adb reverse` nötig. Erlaube eingehende Verbindungen auf TCP-Port 5081 in der Rechner-Firewall und prüfe, ob das WLAN Geräte voneinander isoliert. Ersetze die Beispiel-IP durch die tatsächliche Adresse.

Prüfe auch die zurückgegebene `imageUrl`: Enthält sie einen vom Handy nicht erreichbaren Hostnamen oder eine solche Adresse, können die Personendaten geladen werden, während das Bild fehlt. Die Bild-URL muss auf die API unter einer vom Handy erreichbaren Adresse zeigen, zum Beispiel der Rechner-LAN-IP. Das Manifest erlaubt den für dieses Lehrbeispiel verwendeten HTTP-Verkehr. Öffne diesen Ordner als eigenständiges Android-Studio-Projekt oder führe hier den Wrapper aus:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest # Gerät oder Emulator erforderlich
```

`PersonRepositoryImageTest` verwendet einen Fake-Webservice und prüft Create/Upload, Rollback, Wiederverwendung von Server-URLs, Ersatz-Upload und Bildlöschung. Weitere lokale Tests prüfen Mapping, Use Cases, ViewModel-Verhalten, Navigation sowie erfolgreiches und fehlgeschlagenes Löschen im Repository. Sie benötigen keine laufende API. Instrumentierte Tests prüfen Swipe-Aktionen, kontrollierte Galerieimporte, Save/Cancel und Overlay-Sperren, Snackbar-Positionierung, wartende Meldungen über Hostwechsel hinweg, Action-Callbacks, Editoridentität, Timeout-Neustart sowie Abschluss und Abbruch von Predictive Back. Diese UI-Tests verwenden isolierte Datenports und benötigen keine laufende API. Bei einem Netzwerkfehler prüfe, ob der Dienst läuft und ob die AVD-Weiterleitung oder die in der App eingetragene Rechner-LAN-IP zur gewählten Variante passt.

## Effect-Verarbeitung

Beide ViewModels verwenden den EffectDispatcher aus Shared wie A3_02 und A4_01. launchShowError, launchShowMessage und launchEmit starten Versand aus Intents; showError, showMessage und emit bleiben in laufenden Operationen. Speicherbestätigung und Navigation werden sequenziell gesendet. Ladefehler bleiben im UiState, die Löschbestätigung behält Text, Action-Label und ID. Bild-Session, Guards, UNDISPATCHED-Starts und try/catch/finally bleiben erhalten. Bereits in Shared protokollierte Camera-Cleanup-Fehler werden ohne Throwable weitergereicht. PersonForm und PersonListItem sowie die UI-Abläufe stimmen mit der Room-/Retrofit-Referenz überein; die Persistenz bleibt projektspezifisch.

## Vorgeschlagener Lernpfad

1. `IPersonDao` aus A5_01 mit `IPersonWebservice` vergleichen. JSON-Endpunkte für Personendaten und getrennte Endpunkte für Bild-Upload und Bildlöschung zuordnen.
2. Eine ausgewählte lokale Datei über `ImageRequestPart`, Multipart-Upload, das zurückgegebene `PersonDto.imageUrl` und das UI-Bild verfolgen.
3. Create mit fehlgeschlagenem Upload verfolgen und Rollback sowie Erhalt der lokalen Datei erklären.
4. Update mit lokalem Pfad, Server-URL und ohne Bild vergleichen. Die HTTP-Anfragen für jeden Fall vorhersagen.
5. Erklären, wem nach erfolgreichem Upload welche Ressource gehört und warum eine Server-URL nicht als lokale Datei gelöscht werden darf.
