# Room und Retrofit anhand A5_01 und A5_10

| Thema | A5_01 Room | A5_10 Retrofit |
|---|---|---|
| Datenquelle | IPersonDao | IPersonWebservice |
| Lesen | `Flow<Result<List<PersonListItem>>>` | `suspend selectListItems(): Result<List<PersonListItem>>` |
| Mapping | lokales PersonDto → PersonListItem | Remote-PersonDto → PersonListItem |
| Sortierung | SQL in der DAO-Abfrage | Server |
| Speichern | Repository → DAO, ohne Use Case | `PersonUcSave` → Upload, dann Person |
| Löschen | Repository → DAO | Repository → HTTP, ohne Use Case |
| `imagePath` | Pfad einer lokalen Datei | Lokaler Pfad, nach dem Speichern URL des Servers |
| Aktualisierung | Room meldet jede Änderung | Neuer Abruf |
| UI-State | StateFlow im ViewModel | StateFlow im ViewModel |
| Erstes Laden | `init` startet die Beobachtung | Der Adapter sendet `Read`, sobald die Liste aktiv wird |
| Nach dem Speichern | Die laufende Beobachtung erhält die Änderung | Die Liste wird wieder aktiv und lädt neu |
| Nach dem Löschen | Room meldet die Änderung | Das ViewModel lädt neu |
| Beispieldaten | Beim Anlegen der Datenbank, die Liste füllt sich von selbst | Beim Start der App, die Liste wartet darauf |
| Editor und Navigation | `EditorMode`, Single Backstack | Derselbe Code |

```mermaid
flowchart LR
   subgraph ROOM[A5_01]
      D[DAO / Room] --> RF[Flow / ReadModel]
      RF --> RV[PeopleViewModel / UiState]
      RE[PersonViewModel] --> RP[Repository] --> D
      RV -->|löschen| RP
   end
   subgraph REST[A5_10]
      A[API / Webservice] --> RR[One-Shot ReadModel]
      RR --> V[PeopleViewModel / UiState]
      E[PersonViewModel] --> U[PersonUcSave] --> I[ImageRepository] --> A
      U --> P[PersonRepository] --> A
      V -->|löschen| P
      ACT[Liste wird aktiv] -->|Read| V
      V -->|GET| RR
   end
   RV --> C[Compose]
   V --> C
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef data fill:#dcfce7,stroke:#16a34a
   classDef domain fill:#fee2e2,stroke:#dc2626
   class C,RV,V,ACT,RE,E ui
   class U domain
   class D,RF,RP,A,RR,P,I data
```

## Quellen im Vergleich

A5_10 enthält keine künstlichen Wartezeiten. In A5_01 machen sie das Laden sichtbar. Für Room sind sie nicht nötig.

Beide Projekte behalten bewusst ihre eigene Schnittstelle. Ein Flow vor dem REST-Abruf würde Änderungen versprechen, die der Server nicht meldet.

| Thema | A5_01 Room | A5_10 Retrofit |
|---|---|---|
| ReadModel-Port | [IPersonReadModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt) | [IPersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/readmodels/IPersonReadModel.kt) |
| ReadModel | [PersonReadModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt) | [PersonReadModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/readmodels/PersonReadModel.kt) |
| Listen-ViewModel einschließlich initialem Laden und Delete | [PeopleViewModel.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt) | [PeopleViewModel.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/PeopleViewModel.kt) |
| Aktivierung und State-Collection | [PeopleAdapter.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt) | [PeopleAdapter.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/people/list/comp/PeopleAdapter.kt) |
| Schreiben und Datenaktualisierung | [PersonRepository.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt) | [PersonRepository.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/data/repositories/PersonRepository.kt) |
| Speichern mit Bild | – (ein Write genügt) | [PersonUcSave.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/domain/usecases/PersonUcSave.kt) |

## Folgerungen

- **Liste:** In A5_01 genügt die laufende Beobachtung. In A5_10 löst die Rückkehr zur Liste einen neuen GET aus.
- **Editor und Navigation:** Beide sind in A5_01 und A5_10 gleich. Save greift in keinem Projekt auf das ViewModel der Liste zu.
- **Use Case:** Auch mit Room kann sich ein Use Case lohnen. In A5_02 prüft `TDriveUcSave` vor dem Write eine fachliche Regel. A5_10 hat einen, weil zwei Requests in fester Reihenfolge zusammengehören.

Die gemeinsame Navigation beschreibt [Navigation 3](../03_Navigation3/README.md).
