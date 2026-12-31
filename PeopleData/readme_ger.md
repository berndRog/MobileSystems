# PeopleData

[English](readme.md) | Deutsch

## Zweck

`PeopleData` ist die Android-Library mit der Room-Datenschicht für Personen in den Kapiteln 2 bis 4. Sie wird von A2_04, A3_01 bis A3_05 und A4_01 genutzt.

| Liegt in PeopleData | Bleibt in der App |
| --- | --- |
| Tabelle `Person` (`PersonDto`), `IPersonDao`, `AppDatabasePerson` | Domain: `Person`, `IPersonRepository` |
| Koin-Modul `databaseModulePerson` | `PersonRepository` und das Mapping zwischen `Person` und `PersonDto` |
| Beispieldaten: `Seed`, `SeedDatabase` (im Koin-Modul registriert) und 26 Beispielbilder | UI, ViewModels, Koin-Modul der App, Aufruf von `seedPeople` |

Das Repository bleibt bewusst in der App. Dort lassen sich gezielt Fehler erzeugen, und Sie sehen, wie die Oberfläche reagiert.

Die Apps ab Kapitel 5 (A5_01 und folgende) nutzen PeopleData nicht. Sie bauen ihre Datenschicht selbst.

## Einbindung

Öffnen Sie in Android Studio einen **App-Ordner**. PeopleData hat keinen Launcher und keine eigenen Gradle-Settings. Die App bindet das Modul neben Shared ein:

~~~kotlin
// settings.gradle.kts
include(":PeopleData")
project(":PeopleData").projectDir = file("../PeopleData")

// build.gradle.kts
implementation(project(":Shared"))
implementation(project(":PeopleData"))
~~~

Die Library nutzt das Convention-Plugin `mobile.android.library` aus [build-logic](../build-logic/). Den eigenen Namespace `de.rogallab.mobile.peopledata` setzt sie in [build.gradle.kts](build.gradle.kts). Sie hängt von [Shared](../Shared/readme_ger.md) ab: Converter für `Instant`, Logging, Bereinigung der Eingaben und privater Bildspeicher.

## Inhalt

Die Pfade beziehen sich auf `src/main/java/de/rogallab/mobile/peopledata/`.

| Teil | Pfad | Aufgabe |
| --- | --- | --- |
| `PersonDto` | `data/local/dtos` | Zeile der Tabelle `Person`. Primärschlüssel ist ein UUID-String. |
| `IPersonDao` | `data/local` | `observeAll()` als `Flow`, nach Vornamen sortiert. `findById`, `count`, `insert` (bricht bei Konflikt ab), `update`, `delete`. |
| `AppDatabasePerson` | `data/local/database` | Room-Datenbank, Version 1, mit `InstantIsoStringConverters` aus Shared. |
| `databaseModulePerson(databaseName, ioDispatcher)` | `di` | Registriert Datenbank, DAO, `Seed` und `SeedDatabase` als Singletons. Nutzt `BundledSQLiteDriver`. Standard-Dispatcher ist `Dispatchers.IO`. |
| `Seed` | `data/local` | Erzeugt die 26 Beispielpersonen als `PersonDto`. |
| `SeedDatabase` | `data/local` | Füllt beim Start eine leere Tabelle. |
| Beispielbilder | `src/main/res/drawable` | `man_01` … `man_13`, `woman_01` … `woman_13` |

## Beispieldaten

Alle Apps erhalten dieselben 26 Personen mit festen IDs (`01000000-0000-…` bis `26000000-0000-…`). Es gibt zwei Stufen:

~~~kotlin
seedDatabase.seedPeople(withDetails = false)  // A2_04: nur Namen
seedDatabase.seedPeople(withDetails = true)   // ab A3_01: E-Mail, Telefon, Bild
~~~

Mit `withDetails = true` kopiert `Seed` die Bilder in das private Bildverzeichnis der App. Dafür braucht es `IImageFileStorage` aus Shared. Die App lädt deshalb auch `imageStorageModule`. `Random(0)` erzeugt bei jedem Start dieselben Telefonnummern.

`databaseModulePerson` registriert `Seed` und `SeedDatabase` selbst. Die Apps schreiben dafür keine eigenen Bindings:

~~~kotlin
// databaseModulePerson() in PeopleData
single<Seed> {
   // Ohne imageStorageModule (A2_04) bleibt der Bildspeicher null.
   Seed(_imageFileStorage = getOrNull<IImageFileStorage>())
}
single<SeedDatabase> {
   SeedDatabase(
      _personDao = get<IPersonDao>(),
      _database = get<AppDatabasePerson>(),
      _seed = get<Seed>(),
   )
}
~~~

Die App entscheidet nur, welche Module sie lädt und welche Stufe sie füllt. Beispiel A3_01:

~~~kotlin
// MainApplication.onCreate()
modules(databaseModulePerson(Globals.databaseName))
modules(imageStorageModule(directoryName = Globals.imageDirectoryName))
// …
val seedDatabase: SeedDatabase = get<SeedDatabase>()
appScope.launch { seedDatabase.seedPeople(withDetails = true) }
~~~

A2_04 lädt kein `imageStorageModule`. `getOrNull` liefert dann `null`, und `Seed` arbeitet ohne Bildspeicher. Die Reihenfolge der Module spielt keine Rolle, weil Koin `Seed` erst bei der ersten Anfrage erzeugt. Ruft eine App `seedPeople(withDetails = true)` ohne `imageStorageModule` auf, bricht `Seed` über `checkNotNull` mit einer `IllegalStateException` ab.

Verhalten von `SeedDatabase`:

- Das Seeding läuft bei jedem Start. Nur eine leere Tabelle wird gefüllt. Sonst liefert `seedPeople` den Wert `false`.
- Löschen Sie alle Personen, füllt der nächste Start die Tabelle neu.
- Jede Person ist ein eigener Insert. Endet die App mitten im Seeding, bleibt die Liste unvollständig. Der nächste Start ergänzt sie nicht, denn die Tabelle ist dann nicht mehr leer.
- Eine `CancellationException` wird weitergeworfen. Andere Exceptions werden protokolliert und mit `false` gemeldet.

## Bewusst akzeptierte Einschränkungen

- **Ein Update ohne Treffer fällt nicht auf.** `update` und `delete` melden nicht, wie viele Zeilen sie geändert haben.
- **Kein Schema-Export.** `exportSchema = false`, Version 1. Migrationen gibt es noch nicht.

## Tests

| Test | Art | Inhalt |
| --- | --- | --- |
| `PersonDtoTest` | lokal | Standardwerte, neue UUID je Instanz, Werte aus dem Konstruktor (3 Tests) |
| `PersonDaoInstrumentedTest` | instrumentiert | Einfügen, Finden, Ändern, Löschen, Konflikt bei doppeltem Schlüssel, Sortierung (6 Tests) |
| `DatabaseModuleInstrumentedTest` | instrumentiert | Koin liefert Datenbank, DAO, `Seed` und `SeedDatabase` als Singletons. Seeding ohne Bildspeicher (26 Personen) und mit Fake-Bildspeicher in beiden Modulreihenfolgen (4 Tests) |

Starten Sie die Tests über eine App, die PeopleData einbindet, zum Beispiel vom Repository-Stamm aus:

~~~bash
./gradlew -p A3_01_Material :PeopleData:testDebugUnitTest
ANDROID_SERIAL=emulator-5554 ./gradlew -p A3_01_Material :PeopleData:connectedDebugAndroidTest
~~~
