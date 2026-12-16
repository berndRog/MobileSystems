# Architektur und Abläufe

Stand: AP 11.9. Die Diagramme 1 bis 8 beschreiben den Code von A5_10 in [CodeExamples](CodeExamples.md), 9 und 10 gehören zu A5_11, 11 und 12 zu A5_12. Blau: UI und Navigation. Rot: Domain. Grün: Data.

## 1 – Komponenten

```mermaid
flowchart LR
   LA[PeopleAdapter] --> LV[PeopleViewModel]
   EA[PersonAdapter] --> EV[PersonViewModel]
   LV --> Q[IPersonReadModel]
   LV -->|löschen| P[IPersonRepository]
   EV -->|laden| P
   EV -->|speichern| U[PersonUcSave]
   U --> I[IImageRepository]
   U --> P
   Q -. implementiert .-> QR[PersonReadModel]
   P -. implementiert .-> PR[PersonRepository]
   I -. implementiert .-> IR[ImageRepository]
   QR --> PW[IPersonWebservice]
   PR --> PW
   IR --> IW[IImageWebservice]
   PW --> API[PeopleApi]
   IW --> API
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef domain fill:#fee2e2,stroke:#dc2626
   classDef data fill:#dcfce7,stroke:#16a34a
   class LA,LV,EA,EV ui
   class Q,P,I,U domain
   class QR,PR,IR,PW,IW,API data
```

## 2 – Modelle

```mermaid
flowchart LR
   JSON[JSON der API] <--> D[PersonDto]
   D --> L[PersonListItem] --> LS[PeopleUiState]
   D <--> P[Person] <--> F[PersonForm] --> ES[PersonUiState]
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef domain fill:#fee2e2,stroke:#dc2626
   classDef data fill:#dcfce7,stroke:#16a34a
   class JSON,D data
   class L,P domain
   class LS,F,ES ui
```

## 3 – Erster Start

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI
      participant M as MainActivity
      participant L as Liste
   end
   box rgb(220,252,231) Data
      participant S as SeedApi
      participant A as PeopleApi
   end
   M->>S: auf seedJob warten
   S->>A: GET /people/count
   A-->>S: 0
   loop 26 Beispielpersonen
      S->>A: POST /images
      S->>A: POST /people
   end
   S-->>M: Job beendet
   M->>L: Navigation anzeigen
   L->>A: GET /people
   A-->>L: 26 Personen
```

Sind schon Personen vorhanden, endet das Seeding nach der ersten Antwort.

## 4 – Speichern mit neuem Bild

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI
      participant V as PersonViewModel
   end
   box rgb(254,226,226) Domain
      participant U as PersonUcSave
   end
   box rgb(220,252,231) Data
      participant I as ImageRepository
      participant P as PersonRepository
      participant F as Bildspeicher
   end
   V->>V: Modus Saving
   V->>U: Person und isNew
   U->>I: upload(lokaler Pfad)
   I-->>U: URL
   U->>P: create oder update mit URL
   P-->>U: Result.success
   U->>F: lokale Datei löschen
   U-->>V: Result.success
   V->>V: Effect Saved
```

Ohne neues Bild entfallen der Upload und das Löschen der Datei.

## 5 – Speichern scheitert

```mermaid
flowchart TD
   S[Save] --> B{Neues lokales Bild?}
   B -->|ja| U[POST /images]
   B -->|nein| P[POST oder PUT /people]
   U -->|Erfolg| P
   U -->|Fehler| F1[Kein Request für die Person]
   P -->|Fehler| F2[Hochgeladenes Bild bleibt ohne Verweis]
   P -->|Erfolg| OK[Lokale Datei löschen, Effect Saved]
   F1 --> R[Formular und lokale Datei bleiben erhalten]
   F2 --> R
   R --> S
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef domain fill:#fee2e2,stroke:#dc2626
   classDef data fill:#dcfce7,stroke:#16a34a
   class S,R ui
   class B,F1,F2,OK domain
   class U,P data
```

## 6 – Rückkehr zur Liste

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI und Navigation
      participant E as PersonViewModel
      participant N as AppNavigation
      participant A as PeopleAdapter
      participant L as PeopleViewModel
   end
   box rgb(220,252,231) Data
      participant R as PersonReadModel
   end
   E->>N: Effect Saved oder Cancelled
   N->>N: Pop mit PopReason
   N-->>A: Liste ist aktiv
   A->>L: Read
   L->>R: selectListItems()
   R-->>L: Result mit neuer Liste
```

Die alte Liste bleibt sichtbar, bis die neue da ist. Die Navigation sendet selbst keinen Request.

## 7 – Löschen

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI
      participant A as PeopleAdapter
      participant V as PeopleViewModel
   end
   box rgb(220,252,231) Data
      participant P as PersonRepository
      participant R as PersonReadModel
   end
   A->>V: RequestRemove
   V-->>A: Effect ConfirmRemove, Snackbar mit Aktion
   A->>V: ConfirmRemove
   V->>P: remove(id)
   P-->>V: Result.success
   V->>R: selectListItems()
   V-->>A: Erfolgsmeldung
   R-->>V: neue Liste oder Ladefehler
```

## 8 – Ein neuer Abruf ersetzt den laufenden

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI
      participant V as PeopleViewModel
      participant J1 as alter Job
      participant J2 as neuer Job
   end
   V->>J1: starten
   V->>J1: cancel()
   V->>J2: starten
   J1--xV: CancellationException, kein onSuccess und kein onFailure
   J2-->>V: Result
   V->>V: UiState ändern
```

## 9 – A5_11: Zwei Datenquellen

```mermaid
flowchart LR
   NS[NewsScreen] --> NV[NewsViewModel]
   AS[ArticlesScreen] --> AV[ArticlesViewModel]
   D[ArticleScreen] --> DV[ArticleViewModel]
   NV -->|suchen| Q[INewsReadModel]
   AV -->|beobachten, löschen| P[IArticleRepository]
   DV -->|speichern| P
   Q -. implementiert .-> QR[NewsReadModel]
   P -. implementiert .-> PR[ArticleRepository]
   QR --> W[INewsWebservice] --> API[News API]
   PR --> DAO[IArticleDao] --> DB[(Room)]
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef domain fill:#fee2e2,stroke:#dc2626
   classDef data fill:#dcfce7,stroke:#16a34a
   class NS,NV,AS,AV,D,DV ui
   class Q,P domain
   class QR,PR,W,API,DAO,DB data
```

## 10 – A5_11: Was steht unter dem Suchfeld?

```mermaid
flowchart TD
   S[UiState] --> L{isLoading?}
   L -->|ja| A1[Ladeanzeige]
   L -->|nein| F{loadFailure?}
   F -->|ja| A2[Fehlertext und Erneut versuchen]
   F -->|nein| H{Artikel vorhanden?}
   H -->|ja| A3[Liste]
   H -->|nein| G{hasSearched?}
   G -->|ja| A4[Keine Artikel gefunden]
   G -->|nein| A5[Nichts]
   classDef ui fill:#dbeafe,stroke:#2563eb
   class S,L,F,H,G,A1,A2,A3,A4,A5 ui
```

## 11 – A5_12: Wie eine Seite geladen wird

```mermaid
sequenceDiagram
   participant S as NewsScreen
   participant V as NewsViewModel
   participant P as Pager
   participant Q as NewsPagingSource
   participant A as News API
   S->>V: Search
   V->>P: flatMapLatest startet searchPaged
   P->>Q: load, key = null
   Q->>A: GET page=1
   A-->>Q: 20 Artikel
   Q-->>P: Page, nextKey = 2
   P-->>S: refresh fertig, Liste
   Note over S,P: Der Nutzer scrollt
   S->>P: Zugriff nahe am Ende
   P->>Q: load, key = 2
   Q->>A: GET page=2
   A-->>Q: Fehler
   Q-->>P: LoadResult.Error
   P-->>S: append gescheitert, Liste bleibt
   S->>P: retry
   P->>Q: load, key = 2
```

## 12 – A5_12: Was steht unter dem Suchfeld?

```mermaid
flowchart TD
   H{hasSearched?} -->|nein| A0[Nichts]
   H -->|ja| R{refresh}
   R -->|Loading| A1[Ladeanzeige]
   R -->|Error| A2[Fehlertext und Erneut versuchen]
   R -->|NotLoading| C{Artikel vorhanden?}
   C -->|nein| A3[Keine Artikel gefunden]
   C -->|ja| L[Liste]
   L --> AP{append}
   AP -->|Loading| E1[Am Ende: Ladeanzeige]
   AP -->|Error| E2[Am Ende: Fehlertext und Erneut versuchen]
   AP -->|NotLoading| E3[Am Ende: nichts]
   classDef ui fill:#dbeafe,stroke:#2563eb
   class H,R,C,L,AP,A0,A1,A2,A3,E1,E2,E3 ui
```
