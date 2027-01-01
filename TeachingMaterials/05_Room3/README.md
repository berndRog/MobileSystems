# Room 3: Daten lokal speichern

Referenz: [A5_01_PeopleRoom3](../../A5_01_PeopleRoom3/readme501_ger.md) und [A5_02_UsedCarsRoom3](../../A5_02_UsedCarsRoom3/readme502_ger.md).

Room ist eine Schicht über SQLite. Sie schreiben Entities, DAOs und eine Datenbankklasse. Room erzeugt die Implementierung beim Kompilieren mit KSP und prüft dabei das SQL.

> **Kernaussage:** Room beobachtet eine Abfrage und meldet jede Änderung als Flow. Nach einem Write braucht die Liste keinen weiteren Aufruf.

## Room im Kurs

| Projekt | Room | Neu |
|---|---|---|
| A2_04 bis A4_01 | Fertig aus dem Modul [PeopleData](../../PeopleData/readme_ger.md) | Ein Repository beobachtet die Liste als Flow |
| A5_01 | Eigene Data-Schicht im Projekt | Entity, DAO, Datenbank, ReadModel, Result-Vertrag |
| A5_02 | Drei Tabellen | Fremdschlüssel, 1:N, M:N, JOIN, Converter, Use Case |

## Bausteine in A5_01

| Baustein | Datei | Aufgabe |
|---|---|---|
| Entity | `PersonDto` | Eine Zeile der Tabelle `Person` |
| DAO | `IPersonDao` | SQL-Abfragen und Writes |
| Datenbank | `AppDatabase` | Liste der Tabellen, Zugang zu den DAOs |
| Repository | `PersonRepository` | Lädt und schreibt eine Person, liefert `Result` |
| ReadModel | `PersonReadModel` | Beobachtet die Liste als Flow |
| Koin | `di/appModules.kt` | Baut die Datenbank und verbindet alles |

```mermaid
flowchart LR
   PV[PersonViewModel] --> R[PersonRepository]
   LV[PeopleViewModel] --> RM[PersonReadModel]
   LV -->|löschen| R
   R --> D[IPersonDao]
   RM --> D
   D --> DB[(AppDatabase / SQLite)]
   classDef ui fill:#dbeafe,stroke:#2563eb
   classDef data fill:#dcfce7,stroke:#16a34a
   class PV,LV ui
   class R,RM,D,DB data
```

Lesen und Schreiben sind getrennt. Das Repository arbeitet mit einer Person. Das ReadModel liefert die Werte für die Liste. Beide verwenden dasselbe DAO.

## Entity und DAO

```kotlin
@Entity(tableName = "Person")
data class PersonDto(
   @PrimaryKey
   val id: String,
   val firstName: String,
   val lastName: String,
   val email: String?,
   val phone: String?,
   // Room speichert nur den Pfad. Die Datei liegt im privaten Verzeichnis.
   val imagePath: String?,
)
```

Die Annotationen von Room stehen am DTO. Die Entity `Person` der Domain bleibt frei davon. Das Mapping steht in `data/mapping/mappings.kt`.

```kotlin
@Dao
interface IPersonDao {
   // Room sendet nach jedem Write eine neue Liste.
   @Query("SELECT * FROM Person ORDER BY lastName, firstName")
   fun observeAll(): Flow<List<PersonDto>>

   @Query("SELECT * FROM Person WHERE id = :personId LIMIT 1")
   suspend fun findById(personId: String): PersonDto?

   // ABORT schützt eine vorhandene Person mit derselben ID.
   @Insert(onConflict = OnConflictStrategy.ABORT)
   suspend fun insert(personDto: PersonDto): Long

   @Update
   suspend fun update(personDto: PersonDto): Int

   @Query("DELETE FROM Person WHERE id = :personId")
   suspend fun deleteById(personId: String): Int
   ...
}
```

| Rückgabe | Bedeutung | Passt für |
|---|---|---|
| `Flow<List<PersonDto>>` | Immer wieder eine neue Liste | Eine sichtbare Liste |
| `suspend … : PersonDto?` | Genau ein Ergebnis | Eine Person im Editor laden |
| `Int` bei Update und Delete | Zahl der betroffenen Zeilen | Prüfen, ob der Write gewirkt hat |

## Repository: aus Exceptions wird ein Result

```kotlin
class PersonRepository(
   private val _personDao: IPersonDao,
) : IPersonRepository {

   override suspend fun findById(id: String): Result<Person?> =
      resultOf(block = { _personDao.findById(id)?.toPerson() })
   ...
   override suspend fun update(person: Person): Result<Unit> =
      resultOf(block = { checkUpdated(_personDao.update(person.toPersonDto())) })
   ...
}
```

- `resultOf` aus Shared macht aus einer Exception ein `Result.failure`. Eine `CancellationException` wirft es weiter.
- Room meldet keinen Fehler, wenn ein Update keine Zeile trifft. `checkUpdated` prüft deshalb die Zahl der Zeilen.
- `Result.success(null)` heißt: Diese ID gibt es nicht. Das ist kein Fehler.

## ReadModel: ein Flow für die Liste

```kotlin
override fun observeListItems(): Flow<Result<List<PersonListItem>>> =
   _personDao.observeAll()
      .map { dtos -> Result.success(dtos.map(PersonDto::toPersonListItem)) }
      .flowOn(_dispatcherIo)
      // Ein Fehler beendet den Flow. Retry startet eine neue Collection.
      .catch { throwable ->
         // Ein Abbruch der Coroutine ist kein Lesefehler.
         if (throwable is CancellationException) throw throwable
         emit(Result.failure(throwable))
      }
```

`map` bildet Tabellenzeilen auf Listenwerte ab. `flowOn` verlagert diese Arbeit auf den IO-Dispatcher. `catch` liefert einen Lesefehler als Result. Das `PeopleViewModel` sammelt den Flow und schreibt jede Liste in seinen UiState.

## Datenbank anlegen

```kotlin
single<AppDatabase> {
   Room.databaseBuilder<AppDatabase>(context = androidContext(), name = Globals.databaseName)
      .setDriver(BundledSQLiteDriver())
      .setQueryCoroutineContext(get<CoroutineContext>(named("dispatcherIo")))
      .addCallback(get<SeedDatabase>())
      .build()
}
```

- `BundledSQLiteDriver` bringt eine eigene SQLite-Version mit. Sie ist auf allen Geräten gleich.
- `SeedDatabase` ist ein Callback. Room ruft `onCreate()` nur beim Anlegen der Datenbank auf. Eine später geleerte Tabelle bleibt leer.
- `MainApplication` öffnet die Datenbank früh in einem eigenen Scope. So entstehen die Beispieldaten, ohne den Main Thread zu blockieren.
- `exportSchema = false` und Version 1: Es gibt keine Migration. Nach einer Änderung am Schema muss die App neu installiert werden.

## Beziehungen in A5_02

```mermaid
erDiagram
    Person |o--o{ Car : verkauft
    Person ||--o{ TDrive : faehrt
    Car ||--o{ TDrive : "wird gefahren"
```

| Beziehung | Umsetzung |
|---|---|
| 1:N Verkäufer und Autos | Fremdschlüssel `personId` in `Car` |
| M:N Fahrer und Autos | Eigene Tabelle `TDrive` mit zwei Fremdschlüsseln, Startzeit und Status |

```kotlin
@Entity(
   tableName = "Car",
   foreignKeys = [
      ForeignKey(
         entity = PersonDto::class,
         parentColumns = ["id"],
         childColumns = ["personId"],
         onDelete = ForeignKey.RESTRICT,
      ),
   ],
   // Der Index beschleunigt die Suche nach den Autos eines Verkäufers.
   indices = [Index(value = ["personId"])],
)
```

`RESTRICT` verhindert das Löschen einer Person, die noch Autos verkauft. Die App prüft das vorher nicht. Sie versucht es, Room lehnt ab, und das Repository liefert `Result.failure`.

`TDrive` hat zusätzlich einen eindeutigen Index auf `carId` und `start`. Ein Auto hat zu einer Startzeit höchstens eine Probefahrt.

### Lesen mit JOIN

```kotlin
@Query("""
   SELECT Car.*,
          TRIM(Person.firstName || ' ' || Person.lastName) AS sellerFullName
   FROM Car
   LEFT JOIN Person ON Person.id = Car.personId
   ORDER BY Car.manufacturer, Car.model
""")
fun observeAllWithSeller(): Flow<List<CarListRow>>
```

Der LEFT JOIN behält auch ein Auto ohne Verkäufer. Room beobachtet beide Tabellen. Ändert sich der Name eines Verkäufers, kommt eine neue Autoliste.

Für Tests gibt es zwei Abfragen mit dem Ergebnistyp `Map<PersonDto, List<CarDto>>` (Multimap). Room fasst die Zeilen einer Person zusammen.

### Typen, die SQLite nicht kennt

SQLite kennt weder `List<String>` noch `Instant`. `@ColumnTypeConverters` an `AppDatabase` übersetzt beide:

```kotlin
// Ein Auto hat mehrere Bildpfade. Sie stehen als JSON in einer Spalte.
object StringListColumnConverter {
   @ColumnTypeConverter
   fun fromJson(value: String): List<String> =
      if (value.isBlank()) emptyList()
      else Json.decodeFromString(value)

   @ColumnTypeConverter
   fun toJson(value: List<String>): String =
      Json.encodeToString(value)
}
```

### Wer prüft welche Regel?

| Regel | Prüft |
|---|---|
| Pflichtfelder ausgefüllt | Validator im ViewModel |
| Verkäufer, Fahrer und Auto existieren | Fremdschlüssel |
| Person mit Autos bleibt bestehen | `RESTRICT` |
| Ein Auto je Startzeit | Eindeutiger Index |
| Mehr als 30 Minuten zwischen zwei Probefahrten | Use Case `TDriveUcSave` |

Einen zeitlichen Abstand kann kein Index prüfen. Deshalb liest `TDriveUcSave` erst die Probefahrten des Autos, prüft den Abstand und schreibt erst dann. Person und Auto speichert das ViewModel direkt über das Repository, denn ein Write genügt.

## Tests

| Test | Projekt | Prüft |
|---|---|---|
| `PersonDaoTest` | A5_01 | DAO gegen eine echte Datenbank im Arbeitsspeicher |
| `PersonRepositoryTest` | A5_01 | Result-Vertrag, `success(null)`, Cancellation |
| `PersonReadModelTest` | A5_01 | Flow nach einem Write, Fehler als Result |
| `SeedDatabaseTest` | A5_01, A5_02 | Beispieldaten nur beim Anlegen |
| `UsedCarsRelationshipTest` | A5_02 | JOINs und Multimaps |
| `ForeignKeyTest` | A5_02 | `RESTRICT` und eindeutiger Index |
| `TDriveUcSaveTest` | A5_02 | Abstand von 30 Minuten, ohne Android und Room |

Die DAO-Tests laufen mit Robolectric auf der JVM. Die Datenbank liegt nur im Arbeitsspeicher:

```kotlin
_database = Room.inMemoryDatabaseBuilder<AppDatabase>(
   ApplicationProvider.getApplicationContext<android.content.Context>(),
   AppDatabase::class.java,
)
   .setDriver(AndroidSQLiteDriver())
   .build()
```

Mehr dazu: [Testen](../00_Grundlagen/Testing_ger.md).

## Lernpfad

1. Ordnen Sie `PersonForm`, `Person`, `PersonDto` und `PersonListItem` ihren Schichten zu.
2. Verfolgen Sie einen Write vom Repository bis zur neuen Liste im UiState.
3. Begründen Sie, warum `update()` die Zahl der Zeilen liefert.
4. Leeren Sie die Tabelle und starten Sie die App neu. Warum bleibt sie leer?
5. Zeichnen Sie die drei Tabellen von A5_02 mit ihren Schlüsseln.
6. Ersetzen Sie in `observeAllWithSeller()` den LEFT JOIN durch einen JOIN. Wann sehen Sie einen Unterschied?
7. Löschen Sie eine Person mit Autos. Verfolgen Sie den Fehler bis zur Snackbar.
8. Begründen Sie, warum die Probefahrt einen Use Case hat und das Auto nicht.

Weiter: [Retrofit](../06_Retrofit/README.md) und [Room und Retrofit im Vergleich](../06_Retrofit/RoomVsRetrofit.md).
