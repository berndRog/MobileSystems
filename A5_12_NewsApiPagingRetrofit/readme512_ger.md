# A5_12_NewsApiPagingRetrofit

[English](readme512.md) | Deutsch

## Zielsetzung

Dieses eigenständige Beispiel ergänzt [A5_11_NewsApiRetrofit](../A5_11_NewsApiRetrofit/readme511_ger.md) um Jetpack Paging 3 und einen ausdrücklich konfigurierten Coil-Bildcache. Beide News-Beispiele verwenden einen ReadModel-Lesepfad; diese Variante ergänzt Paging. Suche, Detailansicht, Navigation, Öffnen von URLs und das Speichern/Löschen ausgewählter Artikel in Room behalten ihre bisherigen Verantwortlichkeiten.

Diesen Ordner direkt in Android Studio öffnen. Application-ID: `de.rogallab.mobile.a512newapipaggingretrofit`. Packages bleiben `de.rogallab.mobile`. Die App verwendet ihre eigene Datenbank `news512paging.db`.

## ReadModel und lokale Persistenz

Die REST-Suche folgt Screen → ViewModel → INewsReadModel → NewsReadModel → Pager → NewsPagingSource → Retrofit-Webservice. NewsPagingSource greift direkt auf INewsWebservice zu. DTO-Mapping, Eingabetrimmen und Fehlerklassifikation liegen an dieser Lesegrenze; Article enthält bereits alle benötigten Anzeigefelder. Ein zusätzlicher ListItem-Typ oder SnapshotStore ist hier nicht erforderlich.

ArticleRepository und IArticleRepository bleiben für die lokale Room-Sammlung mit save/remove erhalten. Die REST-Suche greift dagegen direkt über das ReadModel auf INewsWebservice zu und benötigt keine Repository-Zwischenschicht, keinen zusätzlichen ListItem-Typ und keinen SnapshotStore.

| Modul | Lesender REST-Zugriff |
| --- | --- |
| A5_10_PeopleRetrofit | ReadModel mit beobachtbarem SnapshotStore |
| A5_11_NewsApiRetrofit | ReadModel mit suspendierendem Einzelaufruf |
| A5_12_NewsApiPagingRetrofit | ReadModel mit PagingData und Flow |

**Didaktisches Leitprinzip:** Gleiche Architekturprinzipien bedeuten nicht zwangsläufig identische Implementierungen.

NewsPagingSource und NetworkExceptionMapper klassifizieren Fehler einmal an der Data-Grenze; Cancellation wird weitergegeben. ViewModels lokalisieren Meldungen über Shared. PagingSource behält LoadResult.Error und die vorhandenen Retry-/Refresh-Regeln. ConnectionPolicy, Authentifizierung, UiState, Intents, Effects und Coil-Caching bleiben bestehen.

Das Webservice-Interface setzt `language = Globals.language` (derzeit `"de"`) und `sortBy = "publishedAt"` als Standardwerte. A5_12 erhält diese Parameter bei Initial Load, Append, Refresh und Retry. Shared konfiguriert die Maskierung von Authorization, Cookie, Set-Cookie und X-Api-Key unabhängig vom Logging-Level. Die tatsächlich übertragenen Header bleiben unverändert. Die bestehenden Sicherheitstests prüfen Maskierung und Übertragung getrennt.

Der Leseport liegt in `domain/INewsReadModel.kt`; sein Vertrag bleibt `searchPaged(searchText): Flow<PagingData<Article>>`. Transportmodelle sind nach Verantwortung getrennt:

```text
data/local/dtos/ArticleRoomDto.kt
data/remote/dtos/ArticleRemoteDto.kt
data/remote/dtos/NewsResponseDto.kt
data/remote/dtos/SourceDto.kt
data/mapping/ArticleMapping.kt
```

Die Mappings heißen `toArticle()`, `toArticleRoomDto()` und `toArticleOrNull()`. Das Remote-Mapping trimmt URLs, verwirft unbrauchbare URLs und normalisiert leere optionale Strings zu null. Der Response erhält `status`, `code`, `message` und `totalResults`, Quellen erhalten `id` und `name`; aktive API-Vertragstests prüfen diese Transportdetails. Die Umbenennung des Room-DTO ändert weder Article-Tabelle/Spalten noch Datenbankversion oder -name.

Artikel-Save delegiert ohne zusätzliche Demonstrationsverzögerung direkt an Room und lässt die Detailansicht offen. Remove behält seine vorhandene Demonstrationsverzögerung. Es wird keine neue Saving-Sperre eingeführt: Unmittelbar aufeinanderfolgende Save-/Back-Aktionen unterliegen weiterhin der bestehenden ViewModel-/Coroutine-Lebensdauer.

## Paging-Datenfluss

`Search → NewsViewModel → INewsReadModel.searchPaged → Pager → NewsPagingSource → INewsWebservice`

Nur Suchen-Button oder IME-Aktion starten eine Suche. Änderungen am Eingabetext allein erzeugen keine Anfrage. Eine neue Suche beendet mit `flatMapLatest` den vorherigen Suchdatenstrom. Derselbe Begriff kann erneut abgeschickt werden und erzeugt eine neue Generation. `cachedIn(viewModelScope)` erhält geladene Seiten während der ViewModel-Lebensdauer, auch beim Wechsel zur Detailansicht und zurück.

Der Retrofit-Endpunkt bleibt `GET https://newsapi.org/v2/everything` mit `q`, `page`, `pageSize=20` und `sortBy=publishedAt`. Paging beginnt bei Seite 1 und lädt beim Annähern an das Listenende weitere Seiten. initialLoadSize und HTTP-pageSize verwenden beide Globals.pageSize (20). Ein größerer Paging-Load-Hinweis darf die Seitenversätze der API nicht verändern. `prefetchDistance` beträgt 5. Platzhalter sind deaktiviert. Globals.maxResults begrenzt jede Suche auf 100 Ergebnisse.

Die ungefilterte Antwort und `totalResults` bestimmen die nächste Seite. Das Verwerfen ungültiger DTOs ohne URL beendet Paging nicht vorzeitig. Eine leere Serverseite beendet das Nachladen auch bei veraltetem totalResults. API-Kontingente und Tarifgrenzen gelten weiterhin. Neue Nachrichten können Ergebnisse zwischen nummerierten Seiten verschieben; die Liste verwendet Index-Identität und toleriert wiederholte URLs.

`NewsUiState` enthält Eingabetext und die Information, ob eine Suche gestartet wurde. Artikel kommen separat als `Flow<PagingData<Article>>`; der `NewsAdapter` sammelt sie als `LazyPagingItems`. Initiales Laden und Nachladen besitzen getrennte Lade-/Fehlerzustände. Bei fehlgeschlagenem Append bleiben Artikel sichtbar; am Listenende steht Erneut versuchen. Retry wiederholt fehlgeschlagene Seitenanforderungen, Search startet eine neue Suche. Shareds `userMessageOr` lokalisiert bekannte Fehler. Technische Meldungen werden nicht angezeigt, Cancellation wird weitergegeben.

Die Nachrichtensuche verwendet ausschließlich den Paging-Datenstrom aus `searchPaged`; der bisherige Einzelabruf `search` entfällt. Netzwerk-/Live-Vertragstests prüfen NewsPagingSource beziehungsweise den Webservice. Paging-Abhängigkeiten stehen nur im neuen Projekt; Shared, build-logic und der zentrale Versionskatalog bleiben unverändert.

## Navigation und Screen-Layout

Die Multiple-Backstack-Navigationstechnik ist in A5_02, A5_11 und A5_12 identisch. Paging benötigt keine navigationsspezifische Abhängigkeit oder Erweiterung.

```text
ui/navigation/
├── NavigationState.kt
├── Navigator.kt
├── NavigationKeys.kt
├── NavigationEntries.kt
├── RememberNavKey.kt
├── TopLevelKey.kt
├── BackStackOperations.kt
└── comp/
    ├── AppNavigation.kt
    ├── AppNavDisplay.kt
    └── AppBottomNavigation.kt
```

NavigationKeys und AppNavigation sind anwendungsspezifisch. Acht lokale Dateien und die beiden Shared-Typen bilden die wiederverwendbare Navigationstechnik einschließlich Kommentaren und Formatierung. NavigationAnimations und PopReason kommen seit AP 7b.1 aus Shared; die Variantenkomponenten bleiben bis AP 7b.3 lokal.

| Komponente | Verantwortung |
| --- | --- |
| AppNavigation | Owner-gebundene EntryProvider, übergeordnete Listen-ViewModels, Entry-bezogene ArticleViewModels, gemeinsamer Snackbar-State/Controller/Scope und fachliche Callbacks |
| NavigationState | Zwei unabhängige Backstacks, ausgewählter TopLevelKey, Startdestination, transienter PopReason und reaktive lesende Abfragen |
| Navigator | Push/Pop, Tab-Auswahl, System Back, Besitzer-/Besuchs-Guards und Logging |
| RememberNavKey | Typisierte Auswahl mit rememberSerializable und NavKeySerializer speichern |
| NavigationEntries | Dauerhaft unabhängige Decorators aller Stacks und Zusammensetzung der dargestellten Entries |
| AppNavDisplay | NavDisplay, Transitionen, AppTiming und System-Back-Callback |
| AppBottomNavigation | Zustandslose BottomNavigation nur auf Listen, mit einem Icon je Key und NavigationBarItem.selected |

NewsKey ist die Startdestination, gefolgt von ArticlesKey. Diese statische Reihenfolge bestimmt BottomNavigation und Kompositionspositionen der Backstacks/Decorators und muss stabil bleiben. Die Auswahl wird direkt als Key statt als numerischer Index gespeichert. Icons und Texte sind Getter ohne Backing Field und werden nicht serialisiert.

ArticleKey enthält Article, allowSave und entryId. Die URL identifiziert den Artikel, entryId einen Besuch. Erneutes Öffnen desselben Artikels erzeugt einen neuen Entry und ViewModelStore. Wertgleiche wiederhergestellte Keys behalten ihre Besuchsidentität. Der Besitzer ergibt sich aus dem EntryProvider des tatsächlichen Backstacks, auch bei verdeckten und wiederhergestellten Entries, unabhängig vom Zieltyp oder aktuell ausgewählten Tab.

Navigationscallbacks verwenden Navigator. Er prüft Besitzer und vollständigen auslösenden Key beim Aufruf: Verdeckte, entfernte, inaktive und alte Besuche dürfen keinen Push/Pop auslösen. Roots bleiben erhalten; abgewiesene Callbacks verändern weder Stacks noch PopReason. Erneute Tab-Auswahl erhält die Historie. System Back entfernt zuerst das oberste Ziel mit CANCEL, kehrt danach von einer anderen Tab-Wurzel zum erhaltenen Start-Stack zurück und erlaubt erst an dessen Wurzel das Activity-Ende. News-Save lässt den Artikel offen; Toolbar-Back bricht den Besuch ab. SAVE/CANCEL bleiben Darstellungsgründe.

NavigationEntries dekoriert beide Stacks vor der Auswahl der dargestellten Entries mit jeweils eigenem SaveableStateHolder- und ViewModelStore-Decorator. Bei ausgewählten News wird nur dessen vollständiger Stack dargestellt. Andernfalls liegt der vollständige News-Stack als Präfix unter dem ausgewählten Articles-Stack. Damit steht die vorherige Szene für System/Predictive Back bereit, einschließlich erhaltener News-Details. Ein Gestenabbruch verändert die Stacks nicht.

AppNavigation erzeugt NewsViewModel und ArticlesViewModel oberhalb der Entries. ArticleViewModels gehören ihren dekorierten Besuchen: Verdeckte/inaktive Besuche behalten ihre Stores; Pop gibt den Store frei. Ein neuer Besuch erhält ein neues Detail-ViewModel. NewsViewModel erhält seinen vorhandenen cachedIn-Datenstrom und geladene Seiten über normale Detail-/Tabwechsel. Navigation startet weder Suchen noch Pager oder eine zusätzliche parallele Paging-Collection. Ein erneut dargestellter Entry kann den bestehenden gecachten Datenstrom erneut sammeln. NewsAdapter behält collectAsLazyPagingItems sowie LoadState-/Retry-Verarbeitung.

Die Adapter besitzen die Scaffolds; es gibt kein äußeres Scaffold. Gemeinsamer SnackbarHostState und Controller-Scope leben oberhalb von NavDisplay. Die reaktive Abfrage navigationState.isActive(owner, key) aktiviert höchstens einen SnackbarHost, auch während überlappender Transitionen. BottomNavigation erscheint nur auf den beiden Listen; ArticleAdapter behält seinen optionalen Speichern-FAB.

Aktuelle Meldungen, wartende Operationen und Actions überleben Hostwechsel. Lösch-Actions behalten ihr ursprüngliches ViewModel und die konkrete Artikel-URL. Material 3 startet beim Eintritt eines neuen Hosts den vollständigen Timeout der aktuellen Meldung erneut. Es gibt keine zusätzliche Queue oder Zeitsteuerung.

Jeder Adapter übergibt Scaffold-innerPadding direkt an seinen Screen und konsumiert es genau einmal. NewsAdapter verwendet imePadding am gesamten Scaffold: Suche, Liste, Snackbar und BottomNavigation liegen oberhalb der Tastatur. ArticleAdapter verwendet dieselbe IME-Behandlung; sein Scaffold positioniert Snackbar und FAB gemeinsam. ArticleScreen behält Zustand und Lebenszyklusbehandlung der WebView.

RememberNavBackStack speichert beide Historien und Besuchsidentitäten; RememberNavKey speichert die Auswahl und verwendet bei einer lesbaren, aber unzulässigen TopLevel-Auswahl den Start-Key. Tests unterscheiden Serializer-Roundtrips vom Saveable-State-Restore mit StateRestorationTester. Dies sind keine vollständigen Process-Death-Tests. Backstack-Restore persistiert keine cachedIn-Seiten: Ein neuer Prozess oder ein neues ViewModel kann Seiten erneut abrufen. Seiten- und Scrollpositionserhalt werden für normale Ziel- und Tabwechsel geprüft.

## Unterschiedliche Speicheraufgaben

| Mechanismus | Inhalt | Lebensdauer |
| --- | --- | --- |
| Paging `cachedIn` | Geladene Ergebnisseiten | ViewModel-Lebensdauer |
| Coil MemoryCache | Dekodierte Artikelbilder | Begrenzt auf 20 % des App-Speichers |
| Coil DiskCache | Heruntergeladene Bilddateien | Bis 100 MiB in cacheDir/news_images |
| Room | Vom Benutzer gespeicherte Artikel | Persistente lokale Datenbank |

`MainApplication` implementiert `SingletonImageLoader.Factory`. Alle vorhandenen AsyncImage-Aufrufe teilen einen Loader und beide Bildcaches. Die Artikelkarten benötigen keinen eigenen Loader pro Bild. Diese explizite Cache-Konfiguration ist eine zusätzliche technische Funktion, keine Paging-Voraussetzung. Die ungenutzte Koin-ImageLoader-Definition entfällt; AsyncImage verwendet weiterhin die unveränderte Coil-Singleton-Factory einschließlich DebugLogger in Debug-Builds. Coil verwendet seinen eigenen Bildclient; der NewsAPI-Schlüssel gelangt deshalb nicht an fremde Bildserver. Coils Standard-Cache-Policies bleiben aktiv. Es entsteht weder ein JSON-/HTTP-Cache noch ein offline verfügbarer Nachrichtenbestand. Android darf Cache-Dateien entfernen; Cache-Verdrängung und das Löschen gespeicherter Room-Artikel sind unabhängig. Siehe [Coil-Caching](https://coil-kt.github.io/coil/image_loaders/).

Coil verwendet die normalen URL-basierten Bildschlüssel und die größenabhängige Wiederverwendung dekodierter Bilder. Es gibt keine eigenen Schlüssel oder Policies pro Artikelkarte. Eine passende Anfrage kann ein vorhandenes Bild wiederverwenden; Verdrängung, eine andere URL oder eine andere angeforderte Größe können erneutes Laden erfordern. In Room gespeicherte Artikel-URLs garantieren keine offline verfügbaren Bilder. WebView-Ressourcen verwenden die Ladeinfrastruktur der WebView und nicht Coil.

NewsImageCacheTest prüft DataSource und HTTP-Zähler mit einem kontrollierten lokalen PNG-Server und der produktiven Loader-Factory. Nachgewiesen werden NETWORK → MEMORY_CACHE → DISK über eine Loader-Neuerzeugung bei einem Request, ein erzwungener NETWORK-Abruf mit beiden Caches deaktiviert (zweiter Request) und DISK-Wiederverwendung nach Serverabschaltung unter Ausschluss des Memory-Caches. Ein Disk-Treffer funktioniert auch mit deaktiviertem Netzwerk-Cache; ein ungecachtes Offline-Bild liefert ErrorResult. Der Test leitet Cache-Treffer weder aus der Anzeigegeschwindigkeit ab noch benötigt er einen externen Bildserver. Robolectric stellt den Test-Decoder; die Dekodierung auf einem physischen Gerät ist damit nicht geprüft.

## API-Schlüssel und Netzwerk

`NEWS_API_KEY` als Gradle-Property oder in projektlokaler `local.properties` setzen. Die Datei im Repository-Root dient weiterhin als Fallback. Bestehende Gradle-Verknüpfungen und lokale Konfiguration bleiben erhalten. Zugangsdaten nicht committen.

Gradle erzeugt BuildConfig.NEWS_API_KEY; Shareds ApiKeyInterceptor ergänzt X-Api-Key für NewsAPI-Anfragen. Shared liefert Retrofit, Kotlinx Serialization, Verbindungsprüfung, Logging mit Header-Maskierung und NetworkExceptionMapper. Die öffentliche API verwendet ConnectionPolicy.INTERNET. HTTP-Status und Ursache bleiben für Diagnose erhalten; IStringProvider löst Benutzertexte auf.

Room, lokale Artikel-Repositories, Detailansicht und Effects gespeicherter Artikel sind übernommen. Room speichert keine entfernten Suchseiten; ein RemoteMediator ist nicht erforderlich.

## Überprüfung

Aus dem Repository-Verzeichnis ausführen:

```bash
./gradlew -p A5_12_NewsApiPagingRetrofit assembleDebug
./gradlew -p A5_12_NewsApiPagingRetrofit testDebugUnitTest
./gradlew -p A5_12_NewsApiPagingRetrofit connectedDebugAndroidTest
```

Unit-Tests prüfen feste Seitengröße, konfiguriertes Ergebnislimit, Next-/Refresh-Schlüssel, gefilterte/leere Seiten, Cancellation und ursprüngliche Ursachen, wiederholte Suchen, Wiederverwendung nach erneuter Collection, lokalisierte Fehler, serialisierte Besuchsidentität und lokale Persistenz. Der erweiterte NewsImageCacheTest prüft Memory-/Disk-/Netzwerk-/Offline-Verhalten und das Fehlen des API-Key-Headers bei Bildabrufen. Ein echter NewsAPI-Aufruf ist nicht erforderlich.

`src/test/.../AppNavigationTest` führt sieben Compose-Integrationstests mit Robolectric (API 35) aus: echte AppNavigation, Adapter, ViewModels und Pager/PagingSource bei isolierten Datenports. Geprüft werden Seiten-/Scrollpositionserhalt ohne neue Requests, Herkunfts-Tabs, unabhängige Besuche, verspätete Effects, Snackbar-Queue und die Identität einer Lösch-Action. Compose-Effects und Main verwenden explizit denselben UnconfinedTestDispatcher; Transitionen laufen mit virtueller Zeit. Die Paging-UI-Testklassen instrumentieren androidx.paging.compose in ihrem Robolectric-Sandbox, um dessen statischen Android-UI-Dispatcher von anderen Test-Lebenszyklen zu isolieren. Der BottomNavigation-Test verwendet denselben Scheduler-Aufbau. Diese Isolierung ändert weder Produktionscode noch Assertions oder Timeouts. Lokal ohne Emulator starten:

```bash
./gradlew -p A5_12_NewsApiPagingRetrofit :testDebugUnitTest --tests 'de.rogallab.mobile.ui.navigation.AppNavigationTest'
```

`NewsPagingScreenTest` prüft zusätzlich produktives ViewModel, Pager/PagingSource und NewsScreen mit Robolectric. Ein kontrollierter Append-Fehler erhält die erste Seite; UI-Retry wiederholt nur Seite 2 ohne neue Suche, abgesichert durch Request-/Suchzähler. Doppelte URLs, Append, umsortierter Refresh, erhaltener positionsbezogener Scrollzustand und aktuelle Klickziele werden gemeinsam geprüft. Positions-Keys erhalten bei umsortierten Ergebnissen die Position statt der Artikelidentität; ArticleCard besitzt keinen lokalen editierbaren Item-Zustand. Reine URL-Keys würden bei Duplikaten kollidieren und werden nicht eingeführt.

Ein zusätzlicher privater Stack-Harness verwendet NavigationState, Navigator und AppNavDisplay mit denselben produktiven Adaptern und Paging-Komponenten. Er wechselt zwischen zwei offenen Artikelbesuchen, prüft unabhängige ViewModels/Stores, entfernt die Besuche, öffnet denselben Artikel erneut und kontrolliert Seiten/Scrollposition ohne zusätzliche Requests. AppNavigation erhält keine Testparameter.

NavigationStateTest, NavigatorTest, RememberNavKeyTest und NavigationEntriesTest prüfen lesende reaktive Ansichten, Navigations-Guards, Logging, Key-/Stack-Restore, Owner-gebundene Entries und Decorator-/ViewModel-Lebensdauer. Key- und BottomNavigation-Tests sichern den Ein-Icon-Vertrag. Die bisherigen kombinierten Zustandstests werden durch Zustands- und Operationstests ersetzt.

Die JVM-Tests ergänzen Gerätetests. Native IME-/Insets-Eigenschaften, WebView-Rendering und Predictive-Back-Gesten belegen sie nicht.

AppNavigationLayoutTest prüft produktive Navigation und Adapter mit isolierten Datenports: BottomNavigation nur auf Listen, Herkunfts-Tabs, erhaltene Entry-ViewModels, wiederholte Artikelbesuche, Snackbar-/FAB-/BottomBar-/IME-Geometrie, Systemleisten, genau einen Host während Transitionen, Meldungsreihenfolge, Lösch-Actions nach Navigation, Timeout-Neustart und Predictive Back mit Abbruch/Abschluss. Die Paging-Prüfungen ergänzen Nachladen, Seiten-/Scrollpositionserhalt ohne neue Requests, erfolgreichen Retry und erneutes Absenden derselben Suche. Live-NewsAPI ist nicht erforderlich. Prozessende, WebView-Darstellung auf physischen Geräten, Accessibility-/Schriftgrößenvarianten und Bilder über reale Netze bleiben gesonderte Prüfungen.

Der ausdrücklich zu aktivierende Live-Test prüft den Retrofit-/Authentifizierungsvertrag und das Mapping über einen NewsPagingSource-Ladevorgang. Er benötigt Gerät, Internet und API-Kontingent und gehört nicht zum Unit-Test-Lauf:

```bash
./gradlew -p A5_12_NewsApiPagingRetrofit connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=de.rogallab.mobile.data.remote.NewsApiLiveIntegrationTest \
  -Pandroid.testInstrumentationRunnerArguments.runNewsApiLiveTests=true
```

## Didaktik und Lernziele

- Den Einzelseitenabruf aus A5_11 mit PagingSource, Pager, PagingData und LoadState vergleichen.
- Eingabetext, abgeschickte Suche, Listengenerationen, State und Effects unterscheiden.
- Fehlgeschlagenes Nachladen wiederholen, ohne geladene Artikel zu verlieren.
- Seiten-Cache, Bildcache und dauerhaft gespeicherte Benutzerauswahl unterscheiden.
- Gemeinsame Lokalisierung aus Shared nutzen und technische Ursachen für Diagnose erhalten.

## Gemeinsame Navigationskomponenten in Shared – AP 7b.1

NavigationAnimations und PopReason liegen ausschließlich unter Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/. Enter-, SAVE-, CANCEL- und Predictive-Transitionen sind unverändert; die Anwendung liefert weiterhin ihre bisherige Animationsdauer.

BackStackOperations liegt zusätzlich als internal-Helfer in Shared. Die unveränderte lokale Kopie und ihre Tests bleiben bis AP 7b.2 (Single) bzw. AP 7b.3 (Multiple), weil lokale Navigatoren keine internen Shared-Funktionen aufrufen dürfen. Die lokale Dateistruktur oben enthält deshalb zwei Dateien weniger. Die vollständige State-/Navigator-/Display-Auslagerung ist noch nicht erfolgt; AppTiming-Injection und konkrete Keys bleiben vorläufig lokal.

Fachliches Closing, Navigationseffekte, ViewModel-/Decorator-Lebensdauer, Snackbar, Scaffold und Persistenz bleiben unverändert. Die zentralen Helper-Tests verwenden ausschließlich technische serialisierbare Keys. Laufnachweise und Übergangsliste: [AP-7b.1-Prüfbericht](../TeachingMaterials/03_Navigation3/SharedNavigationValidation7b1.md).
