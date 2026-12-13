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

## Multiple-Backstack-Navigation in Shared

Lokal verbleiben ausschließlich die konkreten Keys und die fachliche Verdrahtung:

```text
ui/navigation/
├── NavigationKeys.kt
└── comp/
    └── AppNavigation.kt
```

Shared besitzt die gemeinsamen BackStackOperations, NavigationAnimations und PopReason sowie sieben Multiple-Komponenten: MultiNavigationState, MultiNavigator, MultiNavDisplay, NavigationEntries, RememberNavKey, TopLevelKey und AppBottomNavigation. Die getrennte Single-Variante bleibt eigenständig; Persistenzdetails gehören nicht in die Navigation.

AppNavigation übergibt die statische geordnete topLevelKeys-Liste an rememberMultiNavigationState und die AppTiming-Animationsdauer ausdrücklich an MultiNavDisplay. Der erste Key ist die Startdestination. TopLevelKey ist ein offener technischer Vertrag mit einem Icon und labelRes; konkrete Serializable-Keys, Resource-Getter, Reihenfolge und Visit-IDs bleiben in der Anwendung.

MultiNavigationState stellt unveränderbare reaktive Stack-Ansichten bereit. Mutation und PopReason-Setter bleiben Shared-intern. MultiNavigator prüft den tatsächlichen Owner und den vollständigen auslösenden Visit beim Callback-Aufruf. Verdeckte, entfernte, fremde oder veraltete Visits dürfen keine Historie verändern. Abgewiesene fachliche Pops verändern auch PopReason nicht. Tabwechsel und erneute Tab-Auswahl erhalten alle Historien.

System Back poppt zuerst im ausgewählten Stack. An einer anderen Tab-Wurzel wechselt es zum erhaltenen Start-Stack, ohne andere Historien zu löschen. Erst dessen Root liefert false für das vorhandene Activity-Exit-Verhalten. Dabei bleibt die bisherige CANCEL-Regel der Multiple-Variante erhalten; sie wird nicht künstlich an Single angeglichen.

Die Auswahl wird als typisierter Key gespeichert, niemals als Index. rememberSerializable delegiert über einen konfigurationsgebundenen Serializer an den Android-NavKeySerializer. Lesbare, aber unzulässige Top-Level- oder Detail-Keys fallen auf die Startdestination zurück. Beschädigte Daten werden nicht pauschal verschluckt. Die konkrete App-Key-Serialisierung über die Shared-Modulgrenze wird in NavigationRestorationTest mit der öffentlichen Factory und MultiNavigator geprüft. Das ist Saveable-State-Restore, kein vollständiger Process-Death-Nachweis.

NavigationEntries dekoriert dauerhaft sämtliche Backstacks unabhängig: eigener SaveableStateHolder und ViewModelStore je Stack, auch bei inaktiven Bereichen. Der gesamte Start-Stack bildet das Präfix vor einem ausgewählten anderen Stack. Damit bleiben Owner, Formulare, Scrollpositionen und Entry-ViewModels erhalten; gepoppte Stores werden freigegeben und neue Visits erhalten neue Stores. MultiNavDisplay verbindet diese Entries mit den bestehenden Save-/Cancel-/Predictive-Transitionen und dem Back-Callback.

AppNavigation hält die Listen-ViewModels oberhalb der Entries und löst Detail-ViewModels innerhalb ihrer dekorierten Entries auf. Gemeinsamer SnackbarHostState und langlebiger SnackbarController bleiben lokal oberhalb der Ziele. Adapter behalten eigene Scaffolds, TopAppBars, FABs, IME und Insets; nur der aktive Entry komponiert einen SnackbarHost. BottomNavigation bleibt zustandslos und ausschließlich auf Listen; ihre Liste, Auswahl und Callbacks werden explizit übergeben. Nachrichten und Bestätigungs-Actions behalten ihren ursprünglichen fachlichen Kontext.

Zentrale technische Tests liegen in Shared. App-spezifische Keys, Pfade, fachliche Effects, Save/Cancel, Snackbar, Geometrie und Gesten bleiben in den Anwendungstests. [Aktuelle Prüfungen, Einschränkungen und Bilanz](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b3.md).

News und Articles behalten unabhängige Historien. ArticleKey mit article, allowSave und entryId bleibt lokal. Save kann einen Artikel speichern, ohne einen Pop zu erzwingen.


## Vorgeschlagener Lernpfad

1. Eine Suche von `NewsIntent` über `NewsViewModel`, `INewsReadModel` und `NewsReadModel` bis `INewsWebservice` verfolgen.
2. Ein nullable `ArticleRemoteDto` mit der validierten Domain-Entity `Article` und dem Room-`ArticleRoomDto` vergleichen.
3. Ein Suchergebnis speichern und die einmalige entfernte Antwort mit der lokal beobachteten Artikelliste vergleichen.
4. Die Stellen für Authentifizierung, HTTP-Fehler und Coroutine-Cancellation finden.

Navigations-Abnahme AP 7b.4: 13 technische Shared-Dateien, je zwei lokale Integrationsdateien pro Referenzanwendung. Technische Tests liegen in Shared; echte App-Key-Restoration, fachliche Pfade und Layout-/Gestenfälle bleiben lokal. Aktuelle Laufzahlen und offene Befunde: [AP 7b.4](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b4.md).
