# A5_12_NewsApiPagingRetrofit

[English](readme512.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt erweitert [A5_11_NewsApiRetrofit](../A5_11_NewsApiRetrofit/readme511_ger.md). Dort lädt eine Suche höchstens 20 Artikel. Hier lädt die Liste beim Scrollen weitere Seiten nach. Dafür sorgt die Library [Paging 3](https://developer.android.com/topic/libraries/architecture/paging/v3-overview).

Dazu kommt ein Cache für die Bilder der Artikel.

Alles andere ist gleich wie in A5_11: gespeicherte Artikel in Room, Artikelansicht und zwei Tabs. Von 41 Kotlin-Dateien enthalten 31 denselben Code.

Vorausgesetzt werden A5_11 sowie `flatMapLatest` und `LazyColumn`.

## Lernziele

- Sie können eine `PagingSource` für eine API mit Seitennummern schreiben.
- Sie können die Aufgaben von `Pager`, `PagingSource` und `PagingData` unterscheiden.
- Sie können `refresh` und `append` in der Oberfläche verschieden anzeigen.
- Sie können einen Fehler beim Nachladen wiederholen, ohne Treffer zu verlieren.
- Sie können erklären, wozu `cachedIn` dient.
- Sie können Seiten-Cache, Bild-Cache und Datenbank unterscheiden.

## Was ist anders als in A5_11?

| Thema | A5_11 | A5_12 |
| --- | --- | --- |
| Treffer pro Suche | Höchstens 20 | Höchstens 100, in Seiten zu 20 |
| `INewsReadModel` | `search()`, `suspend` mit `Result` | `searchPaged()`, `Flow<PagingData<Article>>` |
| Treffer | Im `NewsUiState` | Eigener Flow `articles` im ViewModel |
| Ladeanzeige und Fehler | `isLoading`, `loadFailure` | `LoadState` von Paging |
| Alte Suche beenden | `_searchJob?.cancel()` | `flatMapLatest` |
| Retry | Intent `RetryLoad`, sucht neu | `articles.retry()`, wiederholt nur die gescheiterte Seite |
| Doppelte Artikel | Das ReadModel entfernt sie | Bleiben in der Liste, der Key ist die Position |
| Bilder | Standard von Coil | Eigener `ImageLoader` mit festen Grenzen |

## Komponenten

Hier stehen nur die Klassen, die sich von A5_11 unterscheiden.

| Komponente | Aufgabe |
| --- | --- |
| `NewsPagingSource` | Lädt eine Seite und nennt die nächste |
| `NewsReadModel` | Richtet den `Pager` ein |
| `NewsViewModel` | Startet eine Suche und hält die geladenen Seiten |
| `NewsUiState` | Suchtext und `hasSearched` |
| `NewsAdapter` | Sammelt `PagingData` als `LazyPagingItems` |
| `NewsScreen` | Zeigt Treffer und Ladezustand |
| `MainApplication` | Startet Koin und richtet den Bild-Cache ein |

## Weg einer Suche

`NewsScreen` → `NewsViewModel` → `NewsReadModel` → `Pager` → `NewsPagingSource` → `INewsWebservice`

1. `SearchTextChanged` ändert nur den Text im UiState.
2. `Search` setzt `query` im ViewModel. Die Tastatur schließt sich.
3. `flatMapLatest` beendet die alte Suche und startet eine neue.
4. Paging ruft `load()` für Seite 1 auf.
5. Fünf Artikel vor dem Ende der Liste ruft Paging `load()` für die nächste Seite auf.

Derselbe Text lässt sich noch einmal suchen. `SearchQuery` enthält dafür eine Nummer, die mit jeder Suche steigt.

## Seiten laden

| Einstellung | Wert | Grund |
| --- | --- | --- |
| `pageSize` | 20 | Größe einer Seite der API |
| `initialLoadSize` | 20 | Der Standard wäre das Dreifache. Dann passen die Seitennummern nicht mehr. |
| `prefetchDistance` | 5 | Die nächste Seite ist meist da, bevor der Nutzer sie braucht |
| `maxResults` | 100 | Der kostenlose Zugang liefert nicht mehr |

Das Ende ist erreicht, wenn die Antwort leer ist oder alle verfügbaren Treffer geladen sind. Dabei zählt die Antwort **vor** dem Mapping. Das Mapping verwirft Artikel ohne URL. Würde man danach zählen, endete die Liste zu früh.

## Anzeige unter dem Suchfeld

`refresh` gehört zur ersten Seite, `append` zu jeder weiteren.

| Zustand | Anzeige |
| --- | --- |
| Noch nicht gesucht | Nichts |
| `refresh` lädt | Ladeanzeige, keine alten Treffer |
| `refresh` gescheitert | Fehlertext mit „Erneut versuchen“ |
| Fertig, keine Artikel | „Keine Artikel gefunden.“ |
| Fertig, mit Artikeln | Liste |
| `append` lädt | Liste, am Ende eine Ladeanzeige |
| `append` gescheitert | Liste, am Ende Fehlertext mit „Erneut versuchen“ |

Paging selbst behält die alten Treffer, bis die neuen da sind. Der Screen muss sie deshalb ausblenden.

## Caches und Datenbank

| Speicher | Inhalt | Lebensdauer |
| --- | --- | --- |
| `cachedIn` | Geladene Seiten | Solange das ViewModel lebt |
| Coil Memory Cache | Fertige Bilder, bis 20 % des App-Speichers | Solange die App läuft |
| Coil Disk Cache | Bilddateien, bis 100 MiB | Bis Coil oder Android sie entfernt |
| Room | Gespeicherte Artikel | Bis der Nutzer sie löscht |

`cachedIn` erhält Treffer und Scrollposition, wenn der Nutzer einen Artikel öffnet oder den Tab wechselt. Die App sendet dafür keinen neuen Request.

Coil lädt Bilder mit einem eigenen HTTP-Client. Der API-Schlüssel erreicht die Bildserver deshalb nicht.

**Cache beobachten:** Starten Sie die App als Debug-Build. Coil schreibt zu jedem Bild in Logcat, ob es aus dem Speicher, von der Platte oder aus dem Netz kommt.

## Starten

**1. Schlüssel besorgen.** Auf [newsapi.org](https://newsapi.org/) gibt es einen kostenlosen Schlüssel für Entwickler. Die Zahl der Anfragen pro Tag ist begrenzt.

**2. Schlüssel eintragen.** In `A5_12_NewsApiPagingRetrofit/local.properties`:

```properties
NEWS_API_KEY=your_key_here
```

Diese Datei gehört nicht ins Repository. Als Alternative dient die `local.properties` im Hauptordner.

**3. App starten.** Gerät oder Emulator brauchen eine Verbindung zum Internet.

Gradle schreibt den Schlüssel in `BuildConfig`. Er steckt damit in jeder APK und lässt sich auslesen. Für ein Lehrbeispiel ist das in Ordnung. Eine echte App ruft die fremde API über einen eigenen Server auf.

**Requests mitlesen:** Der Filter `package:mine tag:OkHttp` in Logcat zeigt Methode, URL, Status und Größe. Für das JSON stellen Sie in Shared das Level vorübergehend auf `BODY`. Den Schlüssel maskiert der Logger.

## Bewusst akzeptierte Einschränkungen

- **Höchstens 100 Treffer.** Das ist die Grenze des kostenlosen Zugangs.
- **Jede Seite kostet einen Request.** Auch beim Scrollen sinkt das Kontingent pro Tag.
- **Ein Artikel kann doppelt erscheinen.** Kommt während des Scrollens eine neue Nachricht dazu, verschieben sich die Seiten. Die Liste verwendet deshalb die Position als Key und nicht die URL.
- **Paging steht in der Domain.** `INewsReadModel` liefert `PagingData`. Ein eigener Typ müsste Seiten, Ladezustand und Retry nachbauen.
- **Geladene Seiten gehen verloren,** wenn Android den Prozess beendet. Die Navigation wird wiederhergestellt, die Suche nicht.
- **Gespeicherte Artikel brauchen Internet.** Room enthält nur die Daten aus der Suche. Bilder aus dem Cache sind nicht garantiert.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | `PagingSource`, Suche, gespeicherte Artikel, DAO, Repository und Bild-Cache |
| `validation`-Pakete | Fehlerfälle, Cancellation, Netzwerkmeldungen, Navigation, Tastatur, Snackbar und State Restoration |
| `NewsPagingScreenTest` | Laden, Fehler, keine Treffer, Nachladen und Retry mit echtem `Pager` und gesteuertem Webservice |
| `WebserviceContractTest` | Prüft mit einem MockWebServer, welche Requests die App wirklich sendet |
| `NewsApiLiveIntegrationTest` | Ruft die echte News API auf, nur auf Anforderung |

Alle Tests außer dem Live-Test laufen ohne Schlüssel und ohne Internet.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

Der Live-Test braucht einen gültigen Schlüssel:

```bash
./gradlew :connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=de.rogallab.mobile.data.remote.NewsApiLiveIntegrationTest \
  -Pandroid.testInstrumentationRunnerArguments.runNewsApiLiveTests=true
```

## Lernpfad

1. Vergleichen Sie `NewsReadModel` in A5_11 und A5_12. Welche Aufgaben hat Paging übernommen?
2. Lesen Sie `NewsPagingSource.load()`. Woher kommt die Nummer der nächsten Seite, und wann ist sie `null`?
3. Öffnen Sie Logcat mit dem Filter `package:mine tag:OkHttp`. Scrollen Sie und beobachten Sie `page=1`, `page=2`, …
4. Suchen Sie, scrollen Sie weit nach unten und öffnen Sie einen Artikel. Gehen Sie zurück. Warum fehlt ein neuer Request?
5. Schalten Sie Flugmodus ein und WLAN aus. Scrollen Sie weiter. Vergleichen Sie die Anzeige mit einer neuen Suche ohne Netz.
6. Warum stehen Treffer und Ladezustand nicht im `NewsUiState`?
7. Entfernen Sie vorübergehend `cachedIn` und wiederholen Sie Schritt 4. Was ändert sich?
8. Lesen Sie `NewsPagingScreenTest`. Wie hält der Test eine Seite an, um den Ladezustand zu prüfen?
