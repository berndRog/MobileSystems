# Technisches Glossar

Das Glossar gilt für deutschsprachige Quellcodekommentare und Lehrmaterialien in MobileSystems. Englische API- und Klassenbezeichner werden exakt geschrieben. Die deutsche Erläuterung beschreibt, was der Begriff im jeweiligen Zusammenhang bedeutet. Allgemeine Tätigkeiten werden auf Deutsch formuliert, etwa „Wert aktualisieren“, „Änderungen beobachten“, „Ressourcen freigeben“ und „Operation abbrechen“.

## Architektur und Zustand

| Fachbegriff | Verwendung und Bedeutung |
|---|---|
| ViewModel, UiState | Das ViewModel hält und verarbeitet den Zustand der UI. `UiState` ist der Typ beziehungsweise die Rolle des Zustandsmodells. |
| Flow, StateFlow, MutableStateFlow | Ein Flow liefert Werte über die Zeit. StateFlow hält zusätzlich einen aktuellen Wert. MutableStateFlow erlaubt dessen Änderung. |
| State, Immutable State, Single Source of Truth | Für die allgemeine Bedeutung „Zustand“ verwenden. Immutable State bezeichnet unveränderliche Zustandswerte. Single Source of Truth benennt die maßgebliche Datenquelle. |
| Intent, Effect | Ein Intent beschreibt eine Eingabe oder Aktion. Ein Effect beschreibt eine einmalige Anforderung, etwa eine Snackbar oder Navigation. Versand, Verarbeitung und sichtbare Reaktion sind getrennte Schritte. |
| EffectHandler, EffectDelegate | Technische Bezeichner. Der EffectHandler sammelt Effects und reicht sie weiter. Der EffectDelegate stellt den Transport bereit. |
| Repository, ReadModel, UseCase | Ein Repository kapselt den Datenzugriff im Rahmen seines Vertrags. Ein ReadModel liefert Leseprojektionen. Ein Use Case bündelt eine Anwendungsoperation. Exakte Typnamen wie `PersonUcUpdate` bleiben erhalten. |
| Dependency Injection, Scope, Callback, Lifecycle | Abhängigkeiten übergeben, einen Gültigkeitsbereich festlegen, einen Callback ausführen und einen Lifecycle beobachten. Der Kontext bestimmt, welchen Scope der Text meint. |
| Adapter, Screen | Der Adapter verbindet ViewModel, Android-Technik und Screen. Er sammelt UiState und Effects. Der Screen ist zustandslos: Er erhält den UiState (`State ↓`) und meldet Intents (`Event ↑`). |
| MVI, Unidirektionaler Datenfluss | Model-View-Intent. Intents gehen zum ViewModel, der neue UiState geht zum Screen. Daten fließen nur in eine Richtung. |
| Form, Entity, DTO, ListItem | Die Form hält Rohwerte der Eingabe. Die Entity ist das geprüfte Objekt der Domain. Das DTO ist eine Tabellenzeile oder ein JSON-Objekt. Ein ListItem enthält nur die Werte für eine Liste. |
| Validator, EditorMode | Der Validator liefert `null` oder eine Fehlermeldung. Der `EditorMode` beschreibt, was der Editor gerade tut (Loading, LoadFailed, Ready, ImportingImage, Saving), und legt die erlaubten Aktionen fest. |
| Result, `resultOf` | Ein `Result` enthält einen Wert oder einen erwartbaren Fehler. `resultOf` aus Shared macht aus einer Exception ein `Result.failure` und wirft eine `CancellationException` weiter. |
| Snapshot, One-Shot Read | Ein Snapshot ist ein Datenstand zu einem bestimmten Zeitpunkt. Ein One-Shot Read liefert ein einzelnes Ergebnis. Ein Compose Snapshot hat eine eigene Bedeutung für beobachtbare Zustandszugriffe. |

## Koin

| Fachbegriff | Verwendung und Bedeutung |
|---|---|
| Modul, Definition | Ein Koin-Modul sammelt Definitionen. Eine Definition sagt, wie Koin ein Objekt eines Typs erzeugt. |
| `single`, `factory`, `viewModel` | `single` liefert ein Objekt für die ganze App, `factory` bei jeder Anfrage ein neues. `viewModel` legt ein ViewModel im passenden `ViewModelStore` ab. |
| `get`, `koinViewModel`, `koinInject` | `get<T>()` holt im Modul eine andere Definition. `koinViewModel<T>()` und `koinInject<T>()` holen in einem Composable ein ViewModel oder ein anderes Objekt. |
| Qualifier, `parametersOf` | Ein Qualifier wie `named("personEffect")` unterscheidet zwei Definitionen desselben Typs. `parametersOf` übergibt Werte wie eine ID an die Definition. |

## Jetpack Compose

| Fachbegriff | Verwendung und Bedeutung |
|---|---|
| Composable, Composition, Recomposition | Ein Composable beschreibt UI. Die Composition hält diese UI-Beschreibung mit ihrem lokalen Zustand. Bei einer Recomposition wertet Compose betroffene Aufrufe erneut aus. |
| Scaffold, TopAppBar, BottomNavigation, FloatingActionButton (FAB) | Layout und UI-Komponenten. API-Bezeichner wie `NavigationBar` oder `AppBottomNavigation` exakt übernehmen. |
| Snackbar, SnackbarHost, SnackbarHostState | Die Snackbar ist die sichtbare Meldung. Der SnackbarHost stellt sie dar. SnackbarHostState hält die Meldung und koordiniert wartende Anzeigen. |
| Modifier, Slot, State Hoisting | Ein Modifier verändert Verhalten, Layout oder Darstellung. Ein Slot nimmt übergebenen Inhalt auf. State Hoisting verlagert die Zuständigkeit für den Zustand zum Aufrufer. |
| Insets, IME, Viewport, Semantics Node | Insets beschreiben vom System belegte Bereiche. IME bezeichnet die Eingabemethode, häufig die Bildschirmtastatur. Der Viewport ist der sichtbare Ausschnitt. Ein Semantics Node trägt UI-Eigenschaften und Aktionen für Tests und Barrierefreiheit. |

## Navigation 3

| Fachbegriff | Verwendung und Bedeutung |
|---|---|
| Navigation 3, Navigator, Backstack, NavKey | Der Navigator prüft die Voraussetzungen und führt Navigationsoperationen aus. Der Backstack enthält NavKeys. Ein NavKey identifiziert ein Ziel oder einen konkreten Besuch. |
| Single-Backstack-Navigation, Multiple-Backstack-Navigation | Eine Historie beziehungsweise mehrere voneinander unabhängige Historien mit ausgewählter Top-Level-Destination. |
| Top-Level-Destination, Root Entry, Entry, NavEntry, EntryProvider | Die Top-Level-Destination besitzt eine Historie. Deren erster Eintrag ist der Root Entry. Der EntryProvider erzeugt aus einem NavKey einen NavEntry mit Inhalt. |
| Decorator, ViewModelStore, Saveable State | Ein Decorator ergänzt den Entry um Lebensdauer oder Zustand. Der ViewModelStore hält ViewModel-Instanzen für ihre jeweilige Lebensdauer. Saveable State bezeichnet speicherbare Werte, die eine neu aufgebaute Composition wiederherstellen kann. |
| State Restoration, Predictive Back, PopReason | State Restoration stellt gespeicherte Werte wieder her. Ein bestehender ViewModelStore kann einen Tabwechsel überdauern. Gespeicherte Werte können nach einer Neuerstellung des Prozesses ein neues ViewModel initialisieren. Predictive Back zeigt eine Vorschau während der Zurückgeste. Der PopReason beschreibt in Shared die Darstellungsvariante beim Pop. |
| Owner, Visit, EntryId, Guard | Der Owner ist der Top-Level-Key des Backstacks, zu dem ein Entry gehört. Visit bezeichnet einen konkreten Besuch einer Destination. `entryId` trägt die Besuchsidentität. Ein Guard prüft die Voraussetzungen einer Operation. |

## Coroutines und Nebenläufigkeit

| Fachbegriff | Verwendung und Bedeutung |
|---|---|
| Coroutine, CoroutineScope, Dispatcher, Job | Eine Coroutine führt suspendierbare Arbeit aus. Der CoroutineScope bestimmt ihre Lebensdauer, der Dispatcher, wo die Coroutine ausgeführt wird. Ein Job repräsentiert laufende Arbeit und ihren Abbruch. |
| Suspend Function, Cancellation, CancellationException | Im Fließtext „suspendierende Funktion“ und „Abbruch der Coroutine“ verwenden. `CancellationException` bleibt ein technischer Bezeichner. |
| Channel, Mutex | Ein Channel überträgt Werte zwischen Coroutines. Ein Mutex schützt einen Abschnitt vor gleichzeitigem Zugriff. |
| Race Condition, Structured Concurrency | Eine Race Condition macht das Ergebnis von der zeitlichen Reihenfolge konkurrierender Schritte abhängig. Structured Concurrency bindet untergeordnete Coroutines an die Zuständigkeit ihrer Eltern. |

## Datenzugriff und Netzwerk

| Fachbegriff | Verwendung und Bedeutung |
|---|---|
| Room, Retrofit, DAO, DTO, Mapping | Room vermittelt Datenbankzugriffe über DAOs. Retrofit setzt HTTP-Schnittstellen um. DTOs übertragen Daten zwischen Schichten oder Systemen. Mapping bildet diese Daten auf ein anderes Modell ab. |
| Entity (Room), `@Dao`, `@Database` | `@Entity` beschreibt eine Tabelle, `@Dao` ihre Abfragen, `@Database` die Datenbank mit allen Tabellen. Room erzeugt die Implementierung mit KSP. |
| Fremdschlüssel, `RESTRICT`, Index | Ein Fremdschlüssel verweist auf eine Zeile einer anderen Tabelle. `RESTRICT` verhindert das Löschen einer Zeile, auf die noch verwiesen wird. Ein eindeutiger Index verbietet doppelte Werte. |
| JOIN, LEFT JOIN, Multimap | Ein JOIN liest Zeilen aus mehreren Tabellen. Der LEFT JOIN behält auch Zeilen ohne Partner. Eine Multimap (`Map<PersonDto, List<CarDto>>`) fasst die Zeilen je Schlüssel zusammen. |
| Type Converter, Callback, Migration | Ein Type Converter übersetzt Typen, die SQLite nicht kennt, etwa `Instant`. Ein Callback wie `SeedDatabase` läuft beim Anlegen der Datenbank. Eine Migration passt ein vorhandenes Schema an. Die Lehrprojekte haben keine. |
| Paging, PagingSource, Pager, LoadState | Paging lädt Daten seitenweise. Die PagingSource liefert die Seiten. Der Pager koordiniert die Generation. LoadState beschreibt den Ladezustand. |
| Request, Response, Endpoint | Der Request ist die Anfrage, die Response die Antwort und der Endpoint die angesprochene Schnittstelle. Für konkrete HTTP-Methoden und Statuscodes die Originalschreibweise verwenden. |
| Cache, Retry | Ein Cache hält wiederverwendbare Daten. Retry wiederholt eine fehlgeschlagene Operation. Im erklärenden Satz passen „zwischenspeichern“ und „erneut versuchen“. |
| Privater Bildpfad | Pfad einer Bilddatei im privaten Verzeichnis der App. Formular und Datenbank speichern nur diesen Pfad. Die Datei hat einen eigenen Lebenslauf. |
| Photo Picker, Runtime Permission | Der Photo Picker des Systems wählt Bilder ohne Berechtigung. Eine Runtime Permission wie `CAMERA` fragt die App zur Laufzeit an. Der Nutzer kann sie ablehnen oder dauerhaft ablehnen. |
| CameraX, Preview, ImageCapture, VideoCapture | CameraX bindet die Kamera an einen Lifecycle. Preview zeigt den Sucher, ImageCapture nimmt Fotos auf, VideoCapture mit dem Recorder Videos. |
| MediaStore, Content-URI, FileProvider | MediaStore verwaltet freigegebene Medien. Eine Content-URI verweist auf Inhalte eines Providers. Der FileProvider stellt ausgewählte Dateien über Content-URIs bereit. |

## Tests

| Fachbegriff | Verwendung und Bedeutung |
|---|---|
| Unit-Test, Android-Test, Integrationstest, Regressionstest | Die Bezeichnung benennt die Testebene beziehungsweise das Prüfziel. Android-Tests laufen hier instrumentiert auf einem Gerät oder AVD. |
| Test-Fixture, Testhost, Test-Runner, Testisolation | Die Fixture stellt Testdaten und Abhängigkeiten bereit. Der Testhost nimmt die Test-UI auf. Der Test-Runner führt Tests aus. Testisolation begrenzt Seiteneffekte zwischen Fällen. |
| Fake, Mock, Gate | Ein Fake ist eine einfache kontrollierbare Ersatzimplementierung. Ein Mock stellt eine Schnittstelle nach und erlaubt es, beobachtete Aufrufe gegen Erwartungen zu prüfen. Ein Gate hält einen Ablauf an einem definierten Zustand an, bis der Test ihn freigibt. |
| Kurstest, Validierungstest | Ein Kurstest ist kurz und zum Nachbauen gedacht. Ein Validierungstest im Paket `validation` sichert die Musterlösung mit Fehlerfällen und Grenzen ab. |
| Robolectric, In-Memory-Datenbank | Robolectric simuliert Android auf der JVM. Eine In-Memory-Datenbank ist eine echte Room-Datenbank ohne Datei. |
| Test-Dispatcher, Turbine | Ein Test-Dispatcher wie `StandardTestDispatcher` lässt den Test Coroutines schrittweise ausführen. Turbine prüft die Werte eines Flow der Reihe nach. |
| Assertion, Timeout | Eine Assertion prüft eine beobachtete Eigenschaft. Ein Timeout begrenzt die Wartezeit. Die Synchronisation sorgt dafür, dass der Test zum vorgesehenen Zeitpunkt prüft. |

„Keller“, „Lager“ oder „Schmuck“ sind für Backstack, Store und Decorator missverständlich. „Aufhängende Funktion“ und „Stornierung“ passen für Suspend Function und Cancellation nicht. Im Zweifel die API-Schreibweise beibehalten und die konkrete Aufgabe auf Deutsch erklären.
