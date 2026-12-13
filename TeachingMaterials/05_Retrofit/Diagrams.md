# Architektur und Abläufe

Stand: AP 6f.2b.1, tatsächliche Implementierung aus [CodeExamples](CodeExamples.md). Blau: UI/Navigation; Hellrot: Domain; Grün: Data. Sequenzdiagramme verwenden dieselben Layer-Farben für die Beteiligten.

REST-Aufrufe beginnen ohne künstliche Lese-/Schreibverzögerungen. AppTiming steuert ausschließlich Navigationstransitionen; deren Dauer ist kein Schritt der REST-Abläufe. Test-Gates kontrollieren laufende Requests.

## 1 – Komponentenarchitektur A5_10

```mermaid
flowchart LR
   A[PeopleAdapter] --> V[PeopleViewModel / UiState]
   V --> Q[IPersonReadModel]
   V --> U[PersonUcDelete]
   U --> P[IPersonRepository]
   Q -. implementiert .-> R[PersonReadModel]
   P -. implementiert .-> X[PersonRepository]
   R --> W[IPersonWebservice]
   X --> W
   W --> API[PeopleImagesAPI]
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef domain fill:#fee2e2,stroke:#dc2626
   classDef data fill:#dcfce7,stroke:#16a34a
   class A,V ui
   class Q,U,P domain
   class R,X,W,API data
```

## 2 – Liste

```mermaid
flowchart LR
   W[Webservice: GET] --> D[PersonDto]
   D --> M[toPersonListItem]
   M --> L[PersonListItem]
   L --> S[PeopleUiState]
   S --> UI[PeopleScreen]
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef domain fill:#fee2e2,stroke:#dc2626
   classDef data fill:#dcfce7,stroke:#16a34a
   class W,D,M data
   class L domain
   class S,UI ui
```

## 3 – Detail und Schreiben

```mermaid
flowchart LR
   D[PersonDto] <--> P[Person]
   P <--> F[PersonForm]
   F <--> S[PersonUiState]
   T[temporäre Datei] --> U[Multipart Upload]
   U --> D
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef domain fill:#fee2e2,stroke:#dc2626
   classDef data fill:#dcfce7,stroke:#16a34a
   class D,T,U data
   class P domain
   class F,S ui
```

## 4 – Initialer One-Shot Read

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI
      participant A as PeopleAdapter
      participant V as PeopleViewModel
   end
   box rgb(220,252,231) Data
      participant R as PersonReadModel
      participant W as Webservice
   end
   A->>V: aktive Destination: Read
   V->>V: isLoading=true; aktuellen Job zuordnen
   V->>R: selectListItems() ohne künstliches Warten
   R->>W: getAll()
   W-->>R: List<PersonDto>
   R-->>V: Result<List<PersonListItem>>
   V->>V: ensureActive; listItems übernehmen
   V->>V: aktueller Job: isLoading=false
```

## 5 – Save, Rücknavigation und GET

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI und Navigation
      participant E as PersonViewModel
      participant N as Host / SingleNavigator
      participant A as PeopleAdapter
      participant L as PeopleViewModel
   end
   box rgb(254,226,226) Domain
      participant U as Save Use Case
   end
   box rgb(220,252,231) Data
      participant W as Repository / API
   end
   E->>U: validierte Person speichern
   U->>W: JSON und ggf. Bildoperationen
   W-->>U: Result.success
   U-->>E: Bildsession abgeschlossen
   E->>N: Closing-/Navigations-Effect
   N->>N: aktiver Absender; Pop
   N-->>A: isActiveDestination=true
   A->>L: Read
   L->>W: über ReadModel: getAll()
   W-->>L: aktuelle ListItems
```

Fehlgeschlagener Save führt nicht zum erfolgreichen Closing. Cancel verwendet denselben Rückweg, aber ohne Save. Die technische Navigation führt keinen GET aus.

## 6 – Delete und GET

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI
      participant A as Snackbar-Action / Adapter
      participant V as PeopleViewModel
   end
   box rgb(254,226,226) Domain
      participant U as PersonUcDelete
   end
   box rgb(220,252,231) Data
      participant P as Repository
      participant R as ReadModel
   end
   A->>V: ConfirmRemove(ursprüngliche ID)
   V->>U: löschen
   U->>P: findById; remove
   P-->>U: success
   U-->>V: success
   V->>R: eigenständiger Read-Job
   V-->>A: Erfolgsnachricht
   R-->>V: Result mit Liste oder Ladefehler
```

## 7 – Fehler und Retry

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI
      participant A as Adapter
      participant V as ViewModel
   end
   box rgb(220,252,231) Data
      participant R as ReadModel / Mapper
   end
   V->>R: selectListItems() ohne künstliches Warten
   R-->>V: Result.failure(klassifiziert)
   V->>V: loadFailure setzen; listItems erhalten
   V->>V: isLoading=false
   V-->>A: bestehende Fehleransicht mit Retry
   A->>V: RetryLoad
   V->>R: neuer GET
   R-->>V: Result.success
   V->>V: Liste ersetzen; Fehler löschen
```

## 8 – Abbruch eines veralteten Reads

```mermaid
sequenceDiagram
   box rgb(219,234,254) UI
      participant A as Adapter
      participant V as ViewModel
      participant J1 as alter Read-Job
      participant J2 as neuer Read-Job
   end
   A->>V: Read
   V->>J1: starten
   A->>V: neuer erforderlicher Read
   V->>J1: cancel()
   V->>V: isLoading=true
   V->>V: neuen LAZY Job als aktuellen zuordnen
   V->>J2: start()
   J1-->>V: verspätete Antwort
   V->>V: ensureActive verwirft altes Result
   V->>V: alter Abschluss darf Loading nicht ändern
   J2-->>V: aktuelles Result
   V->>V: UiState übernehmen; isLoading=false
```

CancelRead beim Verlassen beendet den aktuellen Read und setzt Loading zurück. Cancellation ist keine fachliche Fehlermeldung. Es gibt keinen globalen Request-Zähler oder Lock.
