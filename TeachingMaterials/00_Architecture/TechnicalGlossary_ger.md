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
| Snapshot, One-Shot Read | Ein Snapshot ist ein Datenstand zu einem bestimmten Zeitpunkt. Ein One-Shot Read liefert ein einzelnes Ergebnis. Ein Compose Snapshot hat eine eigene Bedeutung für beobachtbare Zustandszugriffe. |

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
| Paging, PagingSource, Pager, LoadState | Paging lädt Daten seitenweise. Die PagingSource liefert die Seiten. Der Pager koordiniert die Generation. LoadState beschreibt den Ladezustand. |
| Request, Response, Endpoint | Der Request ist die Anfrage, die Response die Antwort und der Endpoint die angesprochene Schnittstelle. Für konkrete HTTP-Methoden und Statuscodes die Originalschreibweise verwenden. |
| Cache, Retry | Ein Cache hält wiederverwendbare Daten. Retry wiederholt eine fehlgeschlagene Operation. Im erklärenden Satz passen „zwischenspeichern“ und „erneut versuchen“. |
| Editor-Session | Bearbeitung einer Bildauswahl von der Übernahme der Originalpfade bis zum Speichern oder Verwerfen. Abgewählt, zur Löschung vorgesehen und tatsächlich gelöscht beschreiben verschiedene Zustände. |
| MediaStore, Content-URI, FileProvider | MediaStore verwaltet freigegebene Medien. Eine Content-URI verweist auf Inhalte eines Providers. Der FileProvider stellt ausgewählte Dateien über Content-URIs bereit. |

## Tests

| Fachbegriff | Verwendung und Bedeutung |
|---|---|
| Unit-Test, Android-Test, Integrationstest, Regressionstest | Die Bezeichnung benennt die Testebene beziehungsweise das Prüfziel. Android-Tests laufen hier instrumentiert auf einem Gerät oder AVD. |
| Test-Fixture, Testhost, Test-Runner, Testisolation | Die Fixture stellt Testdaten und Abhängigkeiten bereit. Der Testhost nimmt die Test-UI auf. Der Test-Runner führt Tests aus. Testisolation begrenzt Seiteneffekte zwischen Fällen. |
| Fake, Mock, Gate | Ein Fake ist eine einfache kontrollierbare Ersatzimplementierung. Ein Mock stellt eine Schnittstelle nach und erlaubt es, beobachtete Aufrufe gegen Erwartungen zu prüfen. Ein Gate hält einen Ablauf an einem definierten Zustand an, bis der Test ihn freigibt. |
| Assertion, Timeout | Eine Assertion prüft eine beobachtete Eigenschaft. Ein Timeout begrenzt die Wartezeit. Die Synchronisation sorgt dafür, dass der Test zum vorgesehenen Zeitpunkt prüft. |

„Keller“, „Lager“ oder „Schmuck“ sind für Backstack, Store und Decorator missverständlich. „Aufhängende Funktion“ und „Stornierung“ passen für Suspend Function und Cancellation nicht. Im Zweifel die API-Schreibweise beibehalten und die konkrete Aufgabe auf Deutsch erklären.
