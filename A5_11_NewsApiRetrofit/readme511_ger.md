# A5_11_NewsApiRetrofit

[English](readme511.md) | Deutsch

## Ziel und Voraussetzungen

Das Projekt sucht Nachrichten über die [News API](https://newsapi.org/docs/endpoints/everything). Ausgewählte Artikel speichert es auf dem Gerät in Room. Suche und Sammlung liegen in zwei Tabs.

Das Projekt zeigt zwei Datenquellen nebeneinander: REST für die Suche, Room für die Sammlung. Es ist kleiner als [A5_10_PeopleRetrofit](../A5_10_PeopleRetrofit/readme510_ger.md) und kommt ohne Editor und ohne Use Cases aus.

Shared stellt fertige Infrastruktur bereit: Retrofit, OkHttp, Json, Fehlerklassen für das Netzwerk, Effect-Versand, `resultOf` und Navigation mit Tabs.

Vorausgesetzt werden A5_01 für Room, A5_10 für Retrofit sowie Coroutines und Flow.

## Lernziele

- Sie können einen REST-Endpunkt mit Query-Parametern beschreiben.
- Sie können einen API-Schlüssel über einen Interceptor ergänzen.
- Sie können eine laufende Suche durch eine neue ersetzen.
- Sie können Laden, Fehler, keine Treffer und Liste in der Oberfläche unterscheiden.
- Sie können einmaliges Abrufen und reaktives Beobachten in einer App vergleichen.
- Sie können zwei Tabs mit eigenen Backstacks einbinden.

## Zwei Datenquellen

| Thema | Suche | Gespeicherte Artikel |
| --- | --- | --- |
| Quelle | News API | Room |
| Zugriff | `INewsReadModel` | `IArticleRepository` |
| Ergebnis | `suspend`, ein `Result` pro Suche | `Flow`, Room meldet jede Änderung |
| Neue Daten | Erst bei der nächsten Suche | Sofort |
| Schreiben | Nicht möglich | Speichern und Löschen |
| Fehler | Text passend zum Netzwerkfehler | Fester Text |

## Komponenten

| Komponente | Aufgabe |
| --- | --- |
| `MainApplication` | Startet Koin und gibt Basis-URL und API-Schlüssel vor |
| `INewsWebservice` | Endpunkt für die Suche |
| `ArticleRemoteDto`, `ArticleRoomDto` | Artikel im JSON und in der Tabelle |
| `Article` | Artikel in der Domain |
| `NewsReadModel` | Sucht, prüft den Status und entfernt doppelte Artikel |
| `ArticleRepository` | Beobachtet, speichert und löscht Artikel in Room |
| `NewsViewModel` | Hält Suchtext, Treffer, Ladeanzeige und Fehler |
| `ArticlesViewModel` | Beobachtet die Sammlung und löscht nach einer Bestätigung |
| `ArticleViewModel` | Speichert den geöffneten Artikel |
| Adapter und Screens | Verbinden ViewModel, Android-Technik und Darstellung |
| `AppNavigation` | Verbindet Tabs, ViewModels und Snackbar |

Use Cases gibt es hier nicht. Suchen, Speichern und Löschen bestehen jeweils aus einem Aufruf.

## Vertrag mit der News API

`GET /v2/everything` mit diesen Parametern:

| Parameter | Wert | Bedeutung |
| --- | --- | --- |
| `q` | Suchtext | Pflicht |
| `page` | `1` | Die App lädt nur die erste Seite |
| `pageSize` | `20` | `Globals.pageSize` |
| `sortBy` | `publishedAt` | Neueste zuerst |
| `language` | `de` | Nur deutsche Artikel |

Der Schlüssel steht im Header `X-Api-Key`, nie in der URL. `ApiKeyInterceptor` aus Shared ergänzt ihn bei jedem Request.

Die Antwort ist oft lückenhaft. Das Mapping verwirft Artikel ohne URL und macht aus leeren Texten `null`. Danach braucht die App diese Fälle nicht mehr zu prüfen.

## Suche

1. `SearchTextChange` ändert nur den Text im UiState.
2. `Search` bricht eine laufende Suche ab, leert die Liste und startet einen Request.
3. Die Tastatur schließt sich, damit die Treffer sichtbar sind.
4. Ein Erfolg füllt die Liste. Ein Fehler steht als `loadFailure` im UiState.

Antworten kommen nicht immer in der Reihenfolge der Anfragen an. Ohne den Abbruch könnten alte Treffer die neuen ersetzen.

| Zustand | Anzeige unter dem Suchfeld |
| --- | --- |
| `isLoading` | Ladeanzeige |
| `loadFailure` | Fehlertext mit „Erneut versuchen“ |
| `hasSearched` und keine Artikel | „Keine Artikel gefunden.“ |
| Artikel vorhanden | Liste |
| Noch nicht gesucht | Nichts |

„Erneut versuchen“ sucht mit dem Text, der gerade im Suchfeld steht. Ein leerer Suchtext führt nur zu einer kurzen Meldung. Während der neuen Suche bleibt der Fehlertext stehen. Der Button ist gesperrt und zeigt einen kleinen Spinner. Ein zweiter Klick startet so keinen zweiten Request.

## Gespeicherte Artikel

Die URL ist der Primary Key. Wer einen Artikel noch einmal speichert, ersetzt die vorhandene Zeile. Nach jedem Write sendet Room eine neue Liste.

**Löschen:** Wischen → `RequestRemove` → Snackbar mit Aktion → `ConfirmRemove` → `_repository.remove(url)`. Die Rückfrage nennt den Titel des Artikels.

## Artikelansicht

Eine `WebView` zeigt die Webseite des Artikels. `AndroidView` bindet sie in Compose ein. Beide Tabs öffnen dieselbe Ansicht. Der Button zum Speichern erscheint nur, wenn der Artikel aus der Suche kommt.

Der `ArticleKey` enthält den ganzen Artikel und nicht nur eine ID. Die News API kann einen einzelnen Artikel nicht noch einmal liefern.

## Navigation mit Tabs

Jeder Tab hat einen eigenen Backstack. Ein geöffneter Artikel bleibt beim Wechsel des Tabs geöffnet, ebenso Suche und Treffer.

System Back führt zuerst im gewählten Tab zurück, dann zum ersten Tab und erst von dort aus der App.

Technik und Tests dazu liegen in Shared. Weitere Erklärungen stehen in den [Lehrmaterialien zur Navigation](../TeachingMaterials/03_Navigation3/README.md).

## Starten

**1. Schlüssel besorgen.** Auf [newsapi.org](https://newsapi.org/) gibt es einen kostenlosen Schlüssel für Entwickler. Die Zahl der Anfragen pro Tag ist begrenzt.

**2. Schlüssel eintragen.** In `A5_11_NewsApiRetrofit/local.properties`:

```properties
NEWS_API_KEY=your_key_here
```

Diese Datei gehört nicht ins Repository. Als Alternative dient die `local.properties` im Hauptordner.

**3. App starten.** Gerät oder Emulator brauchen eine Verbindung zum Internet.

Gradle schreibt den Schlüssel in `BuildConfig`. Er steckt damit in jeder APK und lässt sich auslesen. Für ein Lehrbeispiel ist das in Ordnung. Eine echte App ruft die fremde API über einen eigenen Server auf.

**Requests mitlesen:** Der Filter `package:mine tag:OkHttp` in Logcat zeigt Methode, URL, Status und Größe. Für das JSON stellen Sie in Shared das Level vorübergehend auf `BODY`. Den Schlüssel maskiert der Logger. Die Datei `Api.http` sendet eine Suche direkt aus der IDE. Tragen Sie dort Ihren Schlüssel nur vorübergehend ein.

## Bewusst akzeptierte Einschränkungen

- **Nur eine Seite.** Die App lädt höchstens 20 Artikel. Weitere Seiten zeigt [A5_12_NewsApiPagingRetrofit](../A5_12_NewsApiPagingRetrofit/readme512_ger.md).
- **Gespeicherte Artikel brauchen Internet.** Room enthält nur die Daten aus der Suche, nicht die Webseite.
- **Artikel mit `http://` öffnen sich nicht.** Android verlangt verschlüsselte Verbindungen. Die meisten Nachrichtenseiten verwenden `https://`.
- **Fehler der Webseite** zeigt die WebView selbst an.

## Tests

| Bereich | Inhalt |
| --- | --- |
| Kurstests | Suche, gespeicherte Artikel, ReadModel, DAO und Repository |
| `validation`-Pakete | Fehlerfälle, Cancellation, Netzwerkmeldungen, Navigation, Tastatur, Snackbar und State Restoration |
| `WebserviceContractTest` | Prüft mit einem MockWebServer, welche Requests die App wirklich sendet |
| `NewsApiIntegrationTest` | Prüft die Bindings in Koin und eine Suche mit festen Antworten (HTTP 200 und 401): Header, Query, Mapping und Fehlermeldung |
| `KoinSetupTest` | Startet Koin mit den Modulen aus `MainApplication` und löst jedes ViewModel auf; fehlt eine Definition, schlägt der Test fehl |

Alle Tests laufen ohne Schlüssel und ohne Internet.

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

Die echte News API prüfen Sie von Hand, in der App oder mit `Api.http`.

## Lernpfad

1. Vergleichen Sie `INewsReadModel` und `IArticleRepository`. Warum liefert nur eines davon einen Flow?
2. Verfolgen Sie eine Suche vom Textfeld bis zur Liste.
3. Suchen Sie schnell nacheinander zwei Begriffe. Was verhindert, dass alte Treffer erscheinen?
4. Schalten Sie den Flugmodus ein und suchen Sie. Verfolgen Sie den Fehler bis zum Text in der Oberfläche.
5. Vergleichen Sie `ArticleRemoteDto`, `Article` und `ArticleRoomDto`.
6. Speichern Sie einen Artikel und wechseln Sie den Tab. Warum ist die Liste schon aktuell?
7. Öffnen Sie in beiden Tabs einen Artikel. Beschreiben Sie beide Backstacks und den Weg von System Back.
8. Wo steht der API-Schlüssel, und wo darf er nicht stehen?
