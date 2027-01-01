# Retrofit: Daten vom Server

Referenz: [A5_10_PeopleRetrofit](../../A5_10_PeopleRetrofit/readme510_ger.md).

HTTP kennt nur Anfrage und Antwort. Ein Aufruf mit Retrofit liefert genau eine Antwort oder eine Exception. Spätere Änderungen auf dem Server meldet er nicht.

| Komponente | Aufgabe |
|---|---|
| `IPersonWebservice` | Endpunkte für Personen |
| `IImageWebservice` | Endpunkt für den Bild-Upload |
| `PersonRepository` | Einzelabruf und Writes, ein Request pro Aufruf |
| `ImageRepository` | Lädt ein Bild hoch und liefert die URL |
| `PersonReadModel` | Ein GET pro Aufruf von `selectListItems()` |
| `PersonUcSave` | Erst Bild hochladen, dann Person speichern |
| `PeopleViewModel` | Hält die Liste im UiState und entscheidet über das Neuladen |
| `PeopleAdapter` | Sendet `Read`, sobald die Liste aktiv wird |
| PeopleApi | Maßgeblicher Bestand, Sortierung und Prüfung der Bildreferenz |

**Liste:** Nur der UiState ist reaktiv. Das ReadModel speichert nichts. Nach der Rückkehr aus dem Editor und nach dem Löschen lädt die App die Liste neu.

**Speichern:** Bild und Person sind zwei Ressourcen. Die Person darf nur auf ein Bild verweisen, das schon auf dem Server liegt. `PersonUcSave` sorgt für diese Reihenfolge.

**Fehler:** `resultOf` macht aus einer Exception ein Result. Der `NetworkExceptionMapper` ordnet Netzwerkfehler ein. Cancellation ist kein Fehler und läuft weiter.

## Zweites Beispiel: Suche in einer fremden API

[A5_11_NewsApiRetrofit](../../A5_11_NewsApiRetrofit/readme511_ger.md) sucht Nachrichten über die News API und speichert Artikel in Room.

| Thema | A5_10 | A5_11 |
|---|---|---|
| API | Eigener Server | Fremder Dienst mit API-Schlüssel |
| Zugriff | Lesen und Schreiben | Nur Lesen |
| Auslöser | Die Liste wird aktiv | Der Nutzer sucht |
| Beim Neuladen | Alte Liste bleibt sichtbar | Liste wird geleert |
| Use Case | `PersonUcSave` für Bild und Person | Keiner, jede Aktion ist ein Schritt |
| Room | Keines | Sammlung gespeicherter Artikel |
| Navigation | Ein Backstack | Zwei Tabs mit eigenem Backstack |

## Drittes Beispiel: Seiten nachladen

[A5_12_NewsApiPagingRetrofit](../../A5_12_NewsApiPagingRetrofit/readme512_ger.md) erweitert A5_11 um Paging 3.

| Thema | A5_11 | A5_12 |
|---|---|---|
| Treffer pro Suche | Eine Seite mit 20 | Bis zu fünf Seiten mit je 20 |
| ReadModel liefert | `Result<List<Article>>` | `Flow<PagingData<Article>>` |
| Ladezustand und Fehler | `NewsUiState` | `LoadState` von Paging |
| Alte Suche beenden | `cancel` | `flatMapLatest` |
| Retry | Sucht noch einmal | Wiederholt die gescheiterte Seite |

## Viertes Beispiel: Beziehungen über REST

[A5_13_UsedCarsRetrofit](../../A5_13_UsedCarsRetrofit/readme513_ger.md) verbindet Oberfläche und Editoren aus [A5_02](../../A5_02_UsedCarsRoom3/readme502_ger.md) mit dem Datenzugriff aus A5_10.

| Thema | A5_02 mit Room | A5_13 mit REST |
|---|---|---|
| Listen | Flow mit JOIN im DAO | Ein Request auf fertige Zeilen vom Server |
| Neu laden | Room meldet jede Änderung | Wenn die Liste aktiv wird und nach dem Löschen |
| Auto speichern | Ein Write | Bilder hochladen, dann das Auto, koordiniert durch `CarUcSave` |
| 30 Minuten zwischen Probefahrten | `TDriveUcSave` in der App | Der Server |
| Löschen mit Bezügen | Room lehnt ab (`RESTRICT`) | Der Server lehnt mit HTTP 409 ab |

Ein JOIN gehört auf den Server. Die App lädt nicht alle Tabellen, um sie selbst zu verbinden.

Weiter: [Diagramme](Diagrams.md), [Erläuterungen](Didactics.md), [Folientexte](Slides.md), [Vergleich mit Room](RoomVsRetrofit.md).
