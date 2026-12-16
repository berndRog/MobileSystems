# Retrofit: Daten vom Server

Referenz: [A5_10_PeopleRetrofit](../../A5_10_PeopleRetrofit/readme510_ger.md), Stand AP 11.9. Testergebnisse stehen in [Validation](Validation.md).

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

Weiter: [Codebeispiele](CodeExamples.md), [Diagramme](Diagrams.md), [Erläuterungen](Didactics.md), [Folientexte](Slides.md), [Quellen](SourceReferences.md), [Vergleich mit Room](../11_ArchitectureComparison/RoomVsRetrofit.md).
