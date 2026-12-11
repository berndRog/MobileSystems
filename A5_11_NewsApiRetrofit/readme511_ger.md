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

resultOf und NetworkExceptionMapper klassifizieren Fehler einmal an der Data-Grenze; Cancellation wird weitergegeben. ViewModels lokalisieren Meldungen über Shared. PagingSource behält LoadResult.Error und die vorhandenen Retry-/Refresh-Regeln. ConnectionPolicy, Authentifizierung, UiState, Intents, Effects und Coil-Caching bleiben bestehen.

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

AppNavigation besitzt Tab-Auswahl, zwei unabhängig dekorierte speicherbare Backstacks und einen gemeinsamen SnackbarHostState/Controller. Dessen CoroutineScope lebt oberhalb von NavDisplay. Aktuelle und wartende Meldungen sowie ausstehende Actions überleben dadurch Ziel- und Tabwechsel. Ein äußeres Scaffold oder zentrale Layoutberechnungen gibt es nicht.

```text
AppNavigation: Tabs + Backstacks + Decorators + gemeinsamer Snackbar-State/Controller
└─ NavDisplay
   ├─ NewsAdapter: Scaffold → TopAppBar, aktiver Host, BottomNavigation, Suche/Liste
   ├─ ArticlesAdapter: Scaffold → TopAppBar, aktiver Host, BottomNavigation, gespeicherte Liste
   └─ ArticleAdapter: Scaffold → TopAppBar, aktiver Host, optionaler Save-FAB, WebView
```

Beide Listen verwenden dieselbe zustandslose AppBottomNavigation. Sie erhält Auswahl und Callback; nur die Navigation verändert Tabs und Backstacks. Die Artikeldetails besitzen keine BottomNavigation und kehren über Zurück zum Herkunfts-Tab zurück. Jeder Backstack behält auch im unsichtbaren Tab eigene SaveableState- und ViewModelStore-Decorators. Screens rendern Inhalt und melden Benutzeraktionen; die Adapter besitzen die Layout-Slots.

Jeder ArticleKey enthält Herkunfts-Tab und speicherbare Besuchs-ID. Die URL bleibt fachliche Artikel-/Room-Identität; zwei Besuche desselben Artikels besitzen unterschiedliche Navigationsidentitäten. Der EntryProvider liest ausgewählten Tab und obersten Key des Herkunfts-Stacks erst innerhalb der Komposition. Nur der konkrete aktive Besuch komponiert einen SnackbarHost, auch während Push/Pop und überlappender Tabtransitionen. Ein wiederhergestellter wertgleicher Key behält dieselbe Besuchsidentität. Predictive Back wechselt den Besitzer erst beim tatsächlichen Pop; Abbruch behält den bisherigen Besitzer.

AppNavigation() erzeugt beide Backstacks und den ausgewählten TopLevel intern und injiziert AppTiming für Animationen. Jeder Stack besitzt dauerhaft komponierte Decorators und einen an seinen Besitzer gebundenen AppNavEntryProvider. Der Provider erhält nur eine lebende List<NavKey> und State<TopLevel>; er mutiert keinen Stack. onNavigateTo(owner, from, destination) und onNavigateBack(owner, from, reason) übertragen Werte statt veränderbarer Listen. AppNavigation prüft ausgewählten Besitzer und vollständigen auslösenden Besuchs-Key, bevor BackStackOperations.add/remove mit Root-Schutz und Alog-Logging aufgerufen wird. Die serialisierten ArticleKey-Felder sourceTab und entryId bleiben erhalten; der gebundene Besitzer identifiziert die Historie unabhängig von Artikeltyp und allowSave. AppNavigator, öffentliche State-Testparameter und globale Navigationsobjekte sind nicht erforderlich. Verspätete Effects eines ausgehenden Tabs werden ignoriert. SAVE/CANCEL und Predictive Back folgen A5_10; News-Save bleibt bei Erfolg und Fehler offen und führt keinen Pop aus.

Scaffolds verwenden die Standard-System-Inset-Verarbeitung von Material 3, wenden innerPadding einmal an und konsumieren es. Artikel-Host und FAB liegen im selben Scaffold; Material 3 positioniert die Snackbar oberhalb des tatsächlichen FAB. Listen-Hosts teilen ihr Scaffold mit der BottomNavigation. NewsAdapter verwendet imePadding am gesamten Scaffold: Suche/Ergebnisse, Snackbar und BottomNavigation nutzen den verbleibenden Bereich; die Navigation bleibt oberhalb der Tastatur erreichbar. ArticleAdapter passt seinen Scaffold-Bereich ebenfalls an IME-Eingaben innerhalb der WebView an. Manuelle FAB-/IME-/Snackbar-Abstände entfallen. Erstellung, Einstellungen und URL-Update der WebView bleiben erhalten.

Ein neu komponierter Material-3-SnackbarHost startet den vollständigen Timeout der aktuellen Meldung erneut. Hostwechsel können ihre Anzeigedauer daher verlängern; das wird wie in den People-Beispielen akzeptiert. Der gemeinsame State erhält Queue und Action-Continuation. Lösch-Actions halten das ursprüngliche Listen-ViewModel und die konkrete URL fest; Navigation ändert das Bestätigungsziel nicht. Eine eigene Queue oder Restzeitberechnung ist nicht erforderlich.

AppNavigationLayoutTest komponiert produktive Navigation, Adapter und ViewModels mit isolierten Datenports und eingebettetem HTML, ohne NewsAPI-Anfragen oder externe Webseiten. Geprüft werden Listen-/Detail-/Tablayout, erhaltener Suchzustand, FAB-/BottomNavigation-/IME-Geometrie, wartende Meldungen, Actions nach Navigation, wiederholte Artikelbesuche in beiden Stacks, wiederhergestellte Key-Gleichheit, schnelle Transitionen, Predictive-Back-Abbruch/-Abschluss und Timeout-Neustart. NavigationKeysTest prüft unterschiedliche Besuchs-IDs und Serialisierung. Die Live-API-Tests bleiben getrennt und benötigen ausdrückliches Opt-in.

## Vorgeschlagener Lernpfad

1. Eine Suche von `NewsIntent` über `NewsViewModel`, `INewsReadModel` und `NewsReadModel` bis `INewsWebservice` verfolgen.
2. Ein nullable `ArticleRemoteDto` mit der validierten Domain-Entity `Article` und dem Room-`ArticleRoomDto` vergleichen.
3. Ein Suchergebnis speichern und die einmalige entfernte Antwort mit der lokal beobachteten Artikelliste vergleichen.
4. Die Stellen für Authentifizierung, HTTP-Fehler und Coroutine-Cancellation finden.
