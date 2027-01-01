# Koin: Abhängigkeiten verbinden

Koin ist ein Werkzeug für Dependency Injection. Jede Klasse erhält ihre Abhängigkeiten über den Konstruktor. Wer sie erzeugt und verbindet, steht an einer Stelle: in den Modulen unter `di/`.

Alle Apps ab [A2_04_LazyColumn](../../A2_04_LazyColumn/readme204_ger.md) verwenden Koin. Der Aufbau ist überall gleich.

> **Kernaussage:** Eine Klasse nennt im Konstruktor, was sie braucht. Koin liefert es. Die Klasse weiß nicht, woher es kommt.

## Ohne und mit Koin

```kotlin
// ohne Koin: das ViewModel baut seine Abhängigkeit selbst
class PeopleViewModel : ViewModel() {
   private val _repository = PersonRepository(...)
}

// mit Koin: die Abhängigkeit kommt über den Konstruktor
class PeopleViewModel(
   private val _repository: IPersonRepository,
) : ViewModel()
```

Der zweite Weg hat drei Vorteile:

- Das ViewModel kennt nur das Interface `IPersonRepository`.
- Ein Test übergibt einen Fake und braucht weder Room noch Netz.
- Eine geänderte Datenquelle betrifft nur das Modul, nicht das ViewModel.

## Die drei Definitionen

| Definition | Lebensdauer | Beispiel |
|---|---|---|
| `single<T> { … }` | Ein Objekt für die ganze App | Datenbank, DAO, Repository, ReadModel |
| `factory<T> { … }` | Bei jeder Anfrage ein neues Objekt | `EffectDelegate` für jedes ViewModel, Use Case |
| `viewModel { … }` | Ein ViewModel je `ViewModelStore` | `PeopleViewModel`, `PersonViewModel` |

Innerhalb einer Definition holt `get<T>()` eine andere Definition. Der Typ steht immer dabei. So sieht man, welche Abhängigkeit gemeint ist.

## Ein Modul aus A2_04

```kotlin
// Klassen der App; PeopleData liefert Datenbank, DAO, Beispieldaten
fun appModule(): Module = module {
   val tag = "<-appModules"

   Alog.i(tag, "single    -> PersonRepository: IPersonRepository")
   single<IPersonRepository> {
      PersonRepository(
         _personDao = get<IPersonDao>()
      )
   }
   Alog.i(tag, "viewModel -> PersonViewModel")
   viewModel {
      PersonViewModel(
         _repository = get<IPersonRepository>(),
      )
   }
   ...
}
```

`IPersonDao` definiert das Modul `databaseModulePerson` aus PeopleData. Koin verbindet Definitionen über Modulgrenzen hinweg.

## Module und Start

| Modul | Herkunft | Inhalt |
|---|---|---|
| `appModule()` | App | Repositories, ReadModels, Use Cases, ViewModels |
| `effectModule()` | App | Ein `EffectDelegate` je Effect-Typ |
| `utilitiesModule()` | Shared | `IStringProvider` |
| `imageStorageModule(…)` | Shared | Bildspeicher und MediaStore |
| `networkModule(…)` | Shared | OkHttp, Json, Retrofit, Fehler-Mapping |
| `databaseModulePerson(…)` | PeopleData | Datenbank, DAO und Beispieldaten für A2_04 bis A4_01 |

`MainApplication` startet Koin einmal beim Start der App:

```kotlin
startKoin {
   androidLogger(Level.DEBUG)
   androidContext(this@MainApplication)
   modules(appModule())
   modules(effectModule())
   modules(utilitiesModule())
   modules(imageStorageModule(Globals.imageDirectoryName))
}
```

Koin erzeugt ein Objekt erst, wenn eine Klasse es anfordert. Auch `single` ist deshalb kein sofortiger Aufbau.

## ViewModels in Compose

```kotlin
val peopleViewModel = koinViewModel<PeopleViewModel>()
```

`koinViewModel` sucht das ViewModel im nächsten `ViewModelStore`. Bei Navigation 3 hat jeder Entry einen eigenen Store. Das Listen-ViewModel liegt oberhalb des Displays und lebt so lange wie `AppNavigation`.

Ein Editor braucht die ID der Person. Sie kommt als Parameter:

```kotlin
entry<PersonKey> { key ->
   // ViewModelStore des Entry: jeder Visit eigenes ViewModel
   val personViewModel = koinViewModel<PersonViewModel> {
      parametersOf(key.personId)
   }
   ...
}
```

Im Modul nimmt die Definition den Parameter entgegen:

```kotlin
// Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
viewModel { parameters ->
   PersonViewModel(
      personId = parameters.getOrNull<String>(),
      _repository = get<IPersonRepository>(),
      ...
   )
}
```

Andere Objekte holt ein Composable mit `koinInject<T>()`, zum Beispiel `AppTiming` oder `IStringProvider`.

## Qualifier: zwei Definitionen desselben Typs

Zur Laufzeit kennt die JVM keine Typargumente. `EffectDelegate<PersonEffect>` und `EffectDelegate<PeopleEffect>` sind für Koin derselbe Typ. Ein Qualifier trennt sie:

```kotlin
val personEffectQualifier = named("personEffect")
val peopleEffectQualifier = named("peopleEffect")

fun effectModule() = module {
   // factory gibt jedem ViewModel einen eigenen Channel für seine Effects.
   factory<EffectDelegate<PersonEffect>>(personEffectQualifier) {
      EffectDelegate<PersonEffect>()
   }
   factory<EffectDelegate<PeopleEffect>>(peopleEffectQualifier) {
      EffectDelegate<PeopleEffect>()
   }
}
```

Dasselbe gilt für den IO-Dispatcher in A5_01: `get<CoroutineDispatcher>(named("dispatcherIo"))`.

## KoinSetupTest

Fehlt eine Definition, scheitert Koin erst zur Laufzeit. Der `KoinSetupTest` jeder App findet den Fehler vorher. Er startet Koin mit denselben Modulen wie `MainApplication` und löst jedes ViewModel auf.

```kotlin
@Test
fun allViewModelsResolve() {
   _viewModels.put("people", _koin.get<PeopleViewModel>())
   _viewModels.put("person", _koin.get<PersonViewModel> { parametersOf(null) })
}
```

Die Liste der Module im Test muss zur Liste in `MainApplication` passen. Ändert sich die eine, muss sich die andere mit ändern.

## Lernpfad

1. Suchen Sie in A2_04 alle Stellen mit `get<…>()`. Zeichnen Sie daraus den Graphen der Abhängigkeiten.
2. Ersetzen Sie in einem Test das Repository durch einen Fake. Warum braucht das ViewModel dafür keine Änderung?
3. Erklären Sie, warum der `EffectDelegate` eine `factory` ist und das Repository ein `single`.
4. Öffnen Sie in A5_01 zweimal hintereinander eine Person. Warum erhält jeder Besuch ein neues ViewModel?
5. Entfernen Sie eine Definition aus `appModule()`. Welcher Test schlägt fehl?

Weiter: [Testen](Testing_ger.md).
