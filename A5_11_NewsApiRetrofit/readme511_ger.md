# A5_11_NewsApiRetrofit

[English](readme511.md) | Deutsch

## Zielsetzung

Dieses Projekt sucht Nachrichten über Retrofit in der [News API](https://newsapi.org/docs/endpoints/everything). **Der Zugriff auf News API ist nur lesend:** Die App sendet für einen Suchbegriff eine GET-Anfrage und zeigt die gelieferten Artikel an. Ausgewählte Artikel können lokal in Room gespeichert oder daraus entfernt werden; diese Aktionen ändern nichts an News API.

## ReadModel und lokale Persistenz

Die REST-Suche folgt Screen → ViewModel → INewsReadModel → NewsReadModel → Retrofit-Webservice. NewsReadModel greift direkt auf INewsWebservice zu. DTO-Mapping, Eingabetrimmen und Fehlerklassifikation liegen an dieser Lesegrenze; Article enthält bereits alle benötigten Anzeigefelder. Ein zusätzlicher ListItem-Typ oder SnapshotStore ist hier nicht erforderlich.

ArticleRepository und IArticleRepository bleiben für die lokale Room-Sammlung mit save/remove erhalten. Die REST-Suche greift dagegen direkt über das ReadModel auf INewsWebservice zu und benötigt keine Repository-Zwischenschicht, keinen zusätzlichen ListItem-Typ und keinen SnapshotStore.

| Modul | Lesender REST-Zugriff |
| --- | --- |
| A5_10_PeopleRetrofit | ReadModel mit beobachtbarem SnapshotStore |
| A5_11_NewsApiRetrofit | ReadModel mit suspendierendem Einzelaufruf |
| A5_12_NewsApiPagingRetrofit | ReadModel mit PagingData und Flow |

**Didaktisches Leitprinzip:** Gleiche Architekturprinzipien bedeuten nicht zwangsläufig identische Implementierungen.

resultOf und NetworkExceptionMapper klassifizieren Fehler einmal an der Data-Grenze; Cancellation wird weitergegeben. ViewModels lokalisieren Meldungen über Shared. A5_11 verwendet einen einzelnen suspendierenden, nicht paginierten Suchaufruf; Paging wird in A5_12 eingeführt. ConnectionPolicy, Authentifizierung, UiState, Intents, Effects und Coil-Caching bleiben bestehen.

Das Webservice-Interface setzt `language = "de"` und `sortBy = "publishedAt"` als Standardwerte. A5_12 erhält diese Parameter bei Initial Load, Append, Refresh und Retry. Shared konfiguriert die Maskierung von Authorization, Cookie, Set-Cookie und X-Api-Key unabhängig vom Logging-Level. Die tatsächlich übertragenen Header bleiben unverändert. Die bestehenden Sicherheitstests prüfen Maskierung und Übertragung getrennt.

## Lernziele

- Einen Retrofit-GET-Endpunkt mit Query-Parametern definieren und den API-Schlüssel über einen OkHttp-Interceptor ergänzen.
- Externe Antwort-DTOs, die Domain-Entity `Article` und das lokal gespeicherte Room-`ArticleRoomDto` unterscheiden.
- Eine einmalige HTTP-Antwort von einem Room-`Flow` für gespeicherte Artikel abgrenzen.
- Ladezustand, Fehler und Navigation im ViewModel behandeln, während REST-Lesezugriffe im ReadModel und lokale Schreibzugriffe im ArticleRepository liegen.

## Datenfluss

`NewsViewModel` prüft den Suchtext und ruft `INewsReadModel.search()` auf. `NewsReadModel` trimmt den Begriff, ruft `INewsWebservice.getEverything()` auf und bildet die Antwort auf Domain-Artikel ab. `INewsWebservice` definiert `GET v2/everything` mit `q`, `page`, `pageSize` und `sortBy=publishedAt`; `Globals.baseUrl` lautet `https://newsapi.org/`. Die Antwort-DTOs erlauben fehlende Felder. Das Mapping verwirft Datensätze ohne verwendbare URL und normalisiert optionale Texte.

Jede Suche lädt **eine Seite**: Das ViewModel nutzt den ReadModel-Standardwert `page = 1`; `Globals.pageSize` ist 50. Die Anfrage enthält zwar die News-API-Parameter `page` und `pageSize`, aber die App besitzt weder eine Paging-Oberfläche noch ein Nachladen weiterer Seiten. `NewsResponseDto.totalResults` ist im Antwortmodell vorhanden, wird aber nicht zum Laden weiterer Seiten genutzt. Die [News-API-Dokumentation beschreibt diese Parameter](https://newsapi.org/docs/endpoints/everything).

Die Oberfläche zeigt Suchergebnisse aus einer einzelnen HTTP-Antwort. `NewsViewModel` hält Suchbegriff, Ladezustand und Artikel in `NewsUiState`; Navigation und Fehler sind einmalige Effects. Der einfache Lesezugriff führt direkt über `INewsReadModel`, ohne eigenen Use Case.

## News-API-Endpunkte

News API bietet zwei relevante Endpunkte für lesende Zugriffe:

| Endpunkt | Zweck | Hier genutzt? |
| --- | --- | --- |
| [`GET /v2/everything`](https://newsapi.org/docs/endpoints/everything) | Sucht Artikel anhand von `q`; mit `sortBy` lassen sich die Ergebnisse sortieren. | Ja. Die App lädt die erste Seite, sortiert nach `publishedAt`. |
| [`GET /v2/top-headlines`](https://newsapi.org/docs/endpoints/top-headlines) | Liefert aktuelle Top-Schlagzeilen, filterbar nach Land, Kategorie oder Quelle, optional mit `q`. | Nein. Dies ist ein alternativer Endpunkt für eine andere Nachrichtenansicht. |

Beide Endpunkte liefern eine Artikelliste; das Retrofit-Interface dieses Projekts definiert jedoch nur `getEverything()`.

## Lokal gespeicherte Artikel

In der Artikeldetailansicht lässt sich ein Artikel in Room speichern. `ArticleRepository` nutzt `IArticleDao` zum Speichern, Entfernen und Beobachten der lokalen Sammlung. Die Artikel-URL ist der Room-Primärschlüssel; dieselbe URL erzeugt daher keinen zweiten Datensatz. Die Ansicht gespeicherter Artikel beobachtet Room-Änderungen über `Flow`. Das ist unabhängig von der Antwort der entfernten Suche. `Article` ist das gemeinsame Domain-Modell und wird sowohl aus dem News-API-DTO als auch aus dem Room-DTO explizit abgebildet.

## API-Schlüssel und Einrichtung

Besorge einen News-API-Schlüssel und setze `NEWS_API_KEY` in `A5_11_NewsApiRetrofit/local.properties` oder übergib ihn als Gradle-Property. Die `local.properties` im Repository-Root dient ebenfalls als Fallback. Den Schlüssel nicht committen. Gradle übernimmt ihn in `BuildConfig.NEWS_API_KEY`; `ApiKeyInterceptor` ergänzt den Header `X-Api-Key`. Ohne konfigurierten Schlüssel wird die Anfrage ohne diesen Header gesendet und News API verweigert den nicht authentifizierten Zugriff. Siehe [Authentifizierung der News API](https://newsapi.org/docs/authentication).

Beispielsweise diese Zeile in die projektlokale Datei eintragen:

```properties
NEWS_API_KEY=your_key_here
```

Öffne diesen Ordner als Android-Studio-Projekt oder führe hier aus:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Die lokalen Unit-Tests verwenden Fake-Webservices und -Repositories. Sie prüfen Request-Mapping, das Verhalten gespeicherter Artikel und die ViewModels ohne echte News-API-Anfragen. Für die Suche in der laufenden App sind Internetzugang und ein gültiger API-Schlüssel erforderlich.

## Gemeinsame Netzwerkinfrastruktur

`MainApplication` registriert das `networkModule(Globals.baseUrl, isDebug = BuildConfig.DEBUG, additionalInterceptors = ...)` aus Shared. A5_11 definiert nur den API-Key-Interceptor, `INewsWebservice` und ReadModel sowie lokales Artikel-Repository. ConnectionChecker, ConnectionInterceptor, NetworkExceptionMapper, OkHttpClient, Json, Logging und Retrofit kommen als Singletons aus Shared.

Die öffentliche URL `https://newsapi.org/` ergibt `ConnectionPolicy.INTERNET`. Das aktive Standardnetzwerk muss die Fähigkeiten INTERNET und VALIDATED besitzen; WLAN und Mobilfunk werden gleich behandelt. INTERNET und ACCESS_NETWORK_STATE sind im Manifest deklariert. Eine erfolgreiche Prüfung garantiert keine Erreichbarkeit des Servers.

Die Remote-DTOs verwenden Kotlinx Serialization (`@Serializable`) und die Json-Konfiguration von Shared. Unbekannte Eigenschaften werden ignoriert; optionale Felder behalten nullable Default-Werte. JSON- und Kotlin-Feldnamen stimmen überein, deshalb ist kein `@SerialName` nötig. `publishedAt` bleibt ein ISO-8601-String und erhält damit den bestehenden Mapping-Vertrag. A5_11 konfiguriert kein Gson mehr.

HTTP-Fehler werden zentral unter Erhaltung von Statuscode und Ursache klassifiziert. `userMessageOr(fallback, stringProvider)` löst erst in der Präsentationsschicht Shared-Ressourcen auf, unter anderem für 400, 401, 403, 429 und 5xx. Serialisierungsfehler behalten den fachlichen Fallback. Eine Antwort mit `status="error"` innerhalb von HTTP 200 wird nicht als leere erfolgreiche Suche behandelt. API-spezifische `code`- und `message`-Felder bleiben im DTO; rohe Servermeldungen werden weder angezeigt noch protokolliert. Bei HTTP-Fehlern bleibt der Fehlerbody über die ursprüngliche HttpException verfügbar. Siehe [News-API-Fehler](https://newsapi.org/docs/errors).

Der API-Key steht ausschließlich im Header `X-Api-Key`, nie als Query-Parameter. Shared verwendet BODY-Logging in Debug und NONE in Release. Der konfigurierte Logger maskiert die Werte von Authorization, Cookie, Set-Cookie und X-Api-Key; die tatsächlichen Request-Header bleiben unverändert. Header-Redaktion bereinigt keine URLs oder Body-Inhalte. Fachliche Tests prüfen Konvertierung und Authentifizierung bei allen Logging-Stufen. Ein separater Maskierungstest setzt HEADERS und BODY am tatsächlich konfigurierten Logger ausdrücklich selbst, unabhängig von der gewählten App-Einstellung.

Das lokale Room-Repository wird nicht durch den Netzwerkmapper geleitet. Result, Flow, State, Navigation und Effects bleiben erhalten. Erneutes Search ist der bestehende Wiederholungsweg; ein eigener Retry-Intent wird nicht eingeführt. Cancellation wird auch bei direkt geworfenen Repository-Exceptions weitergegeben.

Tests verwenden Fakes sowie einen terminalen Test-Interceptor nach dem Logging. So werden der echte Retrofit-Converter und HTTP-Fehlerpfad ohne echten Server oder gültigen Schlüssel geprüft. Client-Kopien ersetzen ausschließlich im Test die Gegenstelle; die Anwendung verwendet einen gemeinsamen Client.

## Separater Live-Integrationstest

`NewsApiLiveIntegrationTest` unter `src/androidTest` prüft den realen NewsAPI-Vertrag. Die Klasse verwendet die produktive MainApplication/Koin-Konfiguration, Shared-Netzwerkkomponenten, Retrofit, Kotlinx Serialization und NewsReadModel ohne Fakes. Lokale Client-Kopien begrenzen `pageSize` auf 1; der Negativtest ersetzt ausschließlich den API-Key-Interceptor. Produktive Singletons und die Schlüsselkonfiguration bleiben unverändert.

Die beiden Testfälle prüfen erfolgreichen Zugriff einschließlich Domain-Mapping sowie HTTP 401 mit ungültigem Schlüssel, Fehlerursache und lokalisierter Meldung. Jeder Fall startet eine Suche. Headlines und feste Ergebnisanzahlen werden nicht erwartet. Ohne verwendbare Artikel schlägt die Mapping-Prüfung fehl, statt ungeprüft erfolgreich zu sein.

Aus diesem Projektverzeichnis gezielt auf dem Pixel 6 ausführen:

```bash
ANDROID_SERIAL=22241FDF600881 ./gradlew :connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=de.rogallab.mobile.data.remote.NewsApiLiveIntegrationTest \
  -Pandroid.testInstrumentationRunnerArguments.runNewsApiLiveTests=true
```

Ohne `runNewsApiLiveTests=true` wird die Klasse übersprungen, auch bei einem allgemeinen Connected-Test-Lauf. Ohne validiertes Internet werden beide Fälle übersprungen. Ohne konfigurierten Schlüssel oder bei HTTP 401 für den konfigurierten Schlüssel wird nur der positive Fall begründet übersprungen; der Negativtest benötigt keinen gültigen Schlüssel. Unerwartete HTTP-Fehler einschließlich 429 sowie Transport- und Deserialisierungsfehler schlagen fehl. Ein Skip bestätigt keinen erfolgreichen API-Zugriff.

Der Test hängt von externem Dienst, Zugangsdaten und Kontingent ab und gehört deshalb nicht zum deterministischen Unit-Test-Lauf. Die lokalen Netzwerkintegrationstests prüfen dieselbe Konvertierung mit kontrollierten Antworten ohne externe Requests. Schlüssel werden ausschließlich im Header übertragen; Testausgaben enthalten nur HTTP-Status und Fehlertyp. Die Live-Client-Kopien enthalten unabhängig von der App-Einstellung kein HTTP-Logging; die Einstellungen der produktiven Singletons bleiben unverändert.

## Effect-Verarbeitung

News-, Article- und Articles-ViewModel verwenden den vorhandenen EffectDispatcher aus Shared. News konfiguriert ausschließlich die Error-Factory; ein künstlicher ShowMessage-Effect ist nicht erforderlich. launchShowError und launchEmit starten Versand aus Intents, showError, showMessage und emit bleiben in der laufenden Suche oder Repository-Operation. Result-Callbacks, Bestätigungen, Navigation und State-Verarbeitung bleiben erhalten. Der Dispatcher protokolliert Fehler mit Ursache einmal; Cancellation erzeugt weder Meldung noch Fehlerlog. Fachliche Entscheidungen und Text/Action-Label der Löschbestätigung bleiben im Feature.

## Navigation, Scaffold-Verantwortung und Snackbars

`AppNavigation` erzeugt `NavigationState` mit `rememberNavigationState()` und merkt sich einen `Navigator(navigationState)`. Zustandsabfragen laufen über `navigationState`, Navigationscallbacks über `navigator`. Listen-ViewModels bleiben oberhalb der Ziele, ArticleViewModels Entry-gebunden; ein gemeinsamer SnackbarHostState/Controller besitzt den langlebigen CoroutineScope. Kein Navigator wird an fachliche ViewModels, Adapter oder Screens weitergereicht; ihre bisherigen Werte, Callbacks, Intents und Effects bleiben erhalten.

```text
ui/navigation/
├─ NavigationState.kt: Zustand, Abfragen, rememberNavigationState()
├─ RememberNavKey.kt: typisierter Auswahl-Key, Saved-State-Serialisierung
├─ NavigationEntries.kt: NavigationState.toDecoratedEntries(), Besitzer-gebundene Dekoration und Zusammensetzung
├─ Navigator.kt: geschützte Operationen und Navigationslogging
├─ NavigationKeys.kt, TopLevelKey.kt: unveränderte Keys und Besuchsidentität
├─ BackStackOperations.kt: befristeter lokaler internal-Helfer
└─ comp/
   ├─ AppNavigation.kt: Zustand + Navigator + ViewModels + Snackbar-State/Controller
   ├─ AppNavDisplay.kt: Anzeige der Entries, Transitionen, Back-Callback
   └─ AppBottomNavigation.kt: zustandslose Tab-Auswahl

AppNavDisplay
├─ NewsAdapter: Scaffold → Toolbar, aktiver Host, BottomNavigation, Suche/Liste
├─ ArticlesAdapter: Scaffold → Toolbar, aktiver Host, BottomNavigation, gespeicherte Liste
└─ ArticleAdapter: Scaffold → Toolbar, aktiver Host, optionaler Save-FAB, WebView
```

### Zustand und Operationen

`NavigationState` stellt `selectedTopLevel`, `startTopLevel`, `backStack`, `popReason`, `stackFor(owner)` und `isActive(owner, key)` bereit. Öffentliche Stack-Abfragen liefern stabile, lebendige, unveränderbare List-Ansichten. Diese erhalten Snapshot-Lesezugriffe statt eingefrorener Kopien. Veränderbare Stack-Daten, MutableState<TopLevelKey> und der Setter des Pop-Grunds bleiben modul-intern. Das begrenzt versehentliche Änderungen über die öffentliche UI-API ohne zusätzliche Interfaces oder ein globales Navigationsobjekt.

Die Factory behält `rememberNavBackStack(...)` und erhält die ausgewählte Destination von `rememberNavKey(topLevelKeys.first())`. Die Auswahl wird jetzt direkt als TopLevelKey in MutableState<TopLevelKey> gespeichert, statt als numerische Position. Die Reihenfolge von topLevelKeys bestimmt weiterhin BottomNavigation und Startdestination, aber nicht mehr die Identität der gespeicherten Auswahl. Navigator weist beim Tabwechsel und bei der Rückkehr zur Startseite direkt Keys zu. Besuchs-Keys und deren Serialisierung bleiben unverändert.

`rememberNavKey` verwendet `rememberSerializable(stateSerializer = ...)` und `mutableStateOf(...)`. Der kleine TopLevelKeyStateSerializer delegiert das Datenformat an NavKeySerializer<NavKey> von Navigation 3: gespeichert werden konkreter Klassenname und serialisierte Key-Daten. Die Deserialisierung prüft ohne ungeprüfte anwendungseigene Casts, ob das Ergebnis ein konfigurierter TopLevelKey ist. Eine lesbare, aber unzulässige Auswahl wie ArticleKey fällt auf die Startdestination zurück. Beschädigte Daten oder fehlende Key-Klassen melden weiterhin Deserialisierungsfehler; sie werden nicht stillschweigend verborgen. Eine Migration numerischer Indizes wird nicht eingeführt.

`Navigator` besitzt `selectTab`, `navigateTo(owner, from, destination)`, `navigateBack(owner, from, reason)` und `onSystemBack()` mit bisherigen Rückgabewerten und Regeln. Push/Pop prüfen den ausgewählten Besitzer und vollständigen auslösenden Key erst beim Aufruf. Verdeckte Entries, inaktive Besitzer und alte Besuche werden abgewiesen; ein wertgleich restaurierter Besuch bleibt gültig. Operationen verwenden den Besitzer-Stack und vorhandene BackStackOperations samt Root-Schutz. `logStacks("initial")`, Tabwechsel, Push/Pop und Rückkehr zur Startseite verwenden denselben Alog-Logger/Tag.

Ein akzeptiertes fachliches Schließen nach Save kann `PopReason.SAVE` anfordern; Zurück beziehungsweise normales Schließen verwendet `CANCEL`. Abgewiesene Navigation ändert den Grund nicht. System Back behält sein bisheriges CANCEL-Verhalten: zuerst den ausgewählten Stack poppen, andernfalls zur Startseite wechseln, ohne Historien zu leeren; nur deren Stack-Wurzel liefert false. `AppNavDisplay` erhält `navigator::onSystemBack` als Callback und beendet die Activity nur bei false. News-Save bleibt bei Erfolg und Fehler offen; kein automatischer SAVE-Pop und keine neue Tab-Reselect-Behandlung werden eingeführt.

### Darstellung und Android-Referenz

Die Trennung folgt dem [Navigation-3-Rezept für mehrere Backstacks des Android-Teams](https://developer.android.com/guide/navigation/navigation-3/recipes/multiple-backstacks): Navigationsdaten gehören zu NavigationState, Operationen zu Navigator. Projektspezifische Guards, Besuchsidentität, Root-Schutz, PopReason und Logging bleiben strenger als im Grundbeispiel. Auch Key-basierte Auswahl und rememberNavKey folgen jetzt dem Rezept. Gegenüber dessen allgemeinem MutableState<NavKey> stellt dieses Projekt MutableState<TopLevelKey> mit Validierung restaurierter Auswahlen bereit. Es wird kein Reselect-Flow eingeführt. Dekoration und Zusammensetzung der Entries liegen jetzt als Composable Extension von NavigationState in NavigationEntries.kt; die Zustandsklasse selbst bleibt auf Daten und Abfragen beschränkt.

`NavigationState.toDecoratedEntries(entryProviderFor)` erzeugt Entries jedes Stacks über `rememberDecoratedNavEntries`, `rememberSaveableStateHolderNavEntryDecorator` und `rememberViewModelStoreNavEntryDecorator`, auch bei unsichtbaren Tabs. Alle Stacks werden unbedingt mit unabhängigen gemerkten Decorator-Instanzen an stabilen Kompositionspositionen dekoriert, bevor die angezeigten Entries ausgewählt werden. Die öffentlichen lesenden Stack-Ansichten bleiben reaktiv. Die Extension verändert weder Navigationszustand noch führt sie Navigationsoperationen aus.

Bei ausgewählter Startseite wird nur deren vollständiger dekorierter Stack zurückgegeben. Andernfalls steht der vollständige Start-Stack vor dem ausgewählten Stack. Damit bleiben auch Start-Details und die vorherige Szene für Predictive Back an einer anderen Tab-Wurzel erhalten. `entryProviderFor(owner)` bindet jeden Provider unabhängig vom ausgewählten Tab an den tatsächlichen Historienbesitzer; verdeckte/restaurierte Entries und verspätete Callbacks behalten ihre Herkunft. Für diesen kurzen Ausdruck mit zwei Zweigen ist kein zusätzlicher Routes-in-use-Helfer nötig.

`AppNavDisplay` ruft jetzt die Extension auf und behält nur NavDisplay, AppTiming/NavigationAnimations, PopReason, System-Back-Callback und Activity-Ende. Die unbedingt ausgeführte Decorator-Schleife bleibt innerhalb seiner Komposition erhalten; sie wird nicht erst bei Tab-Auswahl erzeugt. Ein Predictive-Back-Abbruch ruft die abgeschlossene Back-Operation nicht auf; Stack und PopReason ändern sich dadurch nicht.

Beide Listen verwenden dieselbe zustandslose AppBottomNavigation; Details besitzen keine BottomNavigation. Jeder TopLevelKey liefert ein gefülltes Icon und einen Text über Getter ohne Backing Fields; diese UI-Eigenschaften werden nicht serialisiert. NavigationBarItem hebt die Auswahl über selected hervor; ein Tabwechsel ersetzt das Icon nicht. Ein ArticleKey enthält Artikel, allowSave und eine serialisierte entryId. Die URL ist Domain-/Room-Identität, entryId unterscheidet Besuche. Der Besitzer der Historie entsteht aus dem Besitzer-gebundenen EntryProvider, nicht aus einem serialisierten sourceTab-Feld. Innerhalb der Entry-Komposition liest `navigationState.isActive(owner, key)` aktuelle Auswahl und Stack-Ende. Nur der genaue aktive Besuch zeigt den gemeinsamen Snackbar-Zustand, auch bei überlappenden Transitionen.

### Layout und Meldungslebensdauer

Scaffolds bleiben in den Adaptern. Material 3 verwendet Standard-System-Inset-Verarbeitung, innerPadding wird einmal angewendet/konsumiert und der Artikel-Host teilt sein Scaffold mit dem tatsächlichen FAB. Listen-Hosts teilen ihres mit der BottomNavigation. NewsAdapter verwendet imePadding am gesamten Scaffold; Suche/Ergebnisse, Snackbar und BottomNavigation bleiben im tastaturangepassten Bereich. ArticleAdapter erhält IME-Behandlung sowie bisherige WebView-Erzeugung, Einstellungen und URL-Aktualisierung. Kein äußeres Scaffold, keine manuellen Abstände und keine Layoutänderungen kommen hinzu.

SnackbarController und Scope bleiben oberhalb der Ziele. Ein neuer Material-3-SnackbarHost startet die volle Anzeigedauer der aktuellen Meldung erneut; ein Hostwechsel kann sie verlängern. Dieses akzeptierte Verhalten erhält gemeinsame Meldung, Queue und Action-Fortsetzung. Lösch-Actions halten das ursprüngliche Listen-ViewModel und die URL fest; Navigation ändert das Bestätigungsziel nicht. Es gibt weder eigene Queue noch Countdown.

### Coding Conventions der Navigation

Die Einrückung beträgt drei Leerzeichen. Funktionsdeklarationen ab zwei Parametern verwenden eine Zeile pro Parameter und eine Trailing Comma; Konstruktoren folgen nach Möglichkeit demselben Aufbau. Aufrufe eigener Funktionen und Konstruktoren verwenden Named Arguments, wenn mehrere Werte unterschiedliche Rollen haben, insbesondere owner/from/destination und Booleans. Kurze Aufrufe dürfen einzeilig bleiben. Bekannte Bibliotheks-/Collection-Funktionen, einfache Logging-Aufrufe und Java-Methoden dürfen Positionsargumente behalten. Englische //-Kommentare erläutern Guards, Lebensdauer und nicht offensichtliche Zweige unmittelbar vor dem relevanten Code; KDoc bleibt sinnvoller Schnittstellendokumentation vorbehalten. Deutsche Didaktikblöcke stehen weiterhin am Dateiende. Die Konventionen gelten für Navigation und zugehörige Tests, ohne projektweite Formatierung.

### Navigationsprüfung

`NavigationEntriesTest` verwendet Robolectric-Compose-Tests mit produktiven Decorators und NavDisplay. Geprüft werden Start-/Auswahl-Reihenfolge, vollständiges Start-Stack-Präfix, Reaktivität bei Push/Pop/Tabwechsel, unveränderte Stack-Inhalte und explizite Provider-Besitzer einschließlich gleicher Keys in verschiedenen Historien. Der Fall gleicher Keys untersucht die dekorierte Liste und behauptet keine Unterstützung gleichzeitig dargestellter doppelter Content-Keys als getrennte Szenen. Lebensdauertests entfernen Entries aus der sichtbaren Komposition und prüfen danach denselben Entry-ViewModel/ViewModelStore, gespeicherten Zähler und LazyList-Scrollposition über wiederholte Tabwechsel. Ein verdeckter Entry erhält seinen Zustand nach Pop zurück; nur gepoppte ViewModels werden aufgeräumt, ein neuer Besuch startet frisch. Das belegt die beobachtbare Decorator-Lebensdauer ohne zusätzliche Produktionsschnittstellen für Tests.

`NavigationStateTest` prüft initiale/restaurierte Auswahl, Start-/Root-/Besitzer-Abfragen, Gleichheit aktiver Besuche, unveränderbare lebendige Ansichten und reaktive Snapshot-Reads. `NavigatorTest` erhält die bisherigen Operationsprüfungen und ergänzt Regressionstests für abgewiesene Callbacks/PopReason, unveränderte Reselect-Regeln und Initial-/Push-/Pop-Logging. Unabhängige Stacks, Root-Schutz, späte Effects, gleiche Keys über Besitzer hinweg und Rückkehr über die Startseite bleiben abgedeckt. NavigationKeysTest prüft weiterhin Besuchsidentität und Serialisierung.

Der vorhandene AppNavigationLayoutTest komponiert weiterhin produktive Navigation, Adapter und ViewModels mit isolierten Datenports und Inline-HTML ohne NewsAPI-Anfragen. Er prüft Listen-/Tabzustände, Entry-Scoping, BottomNavigation nur auf Listen, Snackbar-/FAB-/BottomBar-/IME-Geometrie, Queue/Actions, schnelle Wechsel und Predictive Back. Das Refactoring erfordert kein Abschwächen oder Ersetzen dieser UI-Tests. RememberNavKeyTest prüft beide Keys mit dem produktiven Serializer in SavedState und JSON, den Fallback bei unzulässigen Keys sowie Save/Dispose/Restore mit dem Compose StateRestorationTester. Dabei werden Auswahl und beide Historien neu erzeugt; serialisierte Besuchsidentität und Guards bleiben erhalten. Außerdem wird jeder Auswahl-Key unabhängig von seinem Initialwert restauriert. Dies prüft die Saveable-State-Integration, keinen echten Prozesstod oder Activity-Lifecycle-Callbacks. Androids Saved Instance State unterstützt Konfigurations- und Prozesswiederherstellung; ein vollständiger Prozesstod-Test auf dem Gerät bleibt gesondert. Live-API-Tests bleiben getrennt und opt-in.

## Vorgeschlagener Lernpfad

1. Eine Suche von `NewsIntent` über `NewsViewModel`, `INewsReadModel` und `NewsReadModel` bis `INewsWebservice` verfolgen.
2. Ein nullable `ArticleRemoteDto` mit der validierten Domain-Entity `Article` und dem Room-`ArticleRoomDto` vergleichen.
3. Ein Suchergebnis speichern und die einmalige entfernte Antwort mit der lokal beobachteten Artikelliste vergleichen.
4. Die Stellen für Authentifizierung, HTTP-Fehler und Coroutine-Cancellation finden.

## Gemeinsame Navigationskomponenten in Shared – AP 7b.1

NavigationAnimations und PopReason liegen ausschließlich unter Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter-, SAVE-, CANCEL- und Predictive-Transitionen sind unverändert; die Anwendung liefert weiterhin ihre bisherige Animationsdauer.

BackStackOperations liegt zusätzlich als internal-Helfer in Shared. Die unveränderte lokale Kopie und ihre Tests bleiben bis AP 7b.2 (Single) bzw. AP 7b.3 (Multiple), weil lokale Navigatoren keine internen Shared-Funktionen aufrufen dürfen. Die lokale Dateistruktur oben enthält deshalb zwei Dateien weniger. Die vollständige State-/Navigator-/Display-Auslagerung ist noch nicht erfolgt; AppTiming-Injection und konkrete Keys bleiben vorläufig lokal.

Fachliches Closing, Navigationseffekte, ViewModel-/Decorator-Lebensdauer, Snackbar, Scaffold und Persistenz bleiben unverändert. Die zentralen Helper-Tests verwenden ausschließlich technische serialisierbare Keys. Laufnachweise und Übergangsliste: [AP-7b.1-Prüfbericht](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
