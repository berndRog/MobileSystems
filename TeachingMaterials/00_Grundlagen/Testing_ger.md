# Testen

Jede App bringt eigene Tests mit. Shared und PeopleData prüfen ihre Technik selbst. Die Tests sind Teil der Musterlösung: Sie zeigen, wie man den Code prüft, und sichern ihn gegen Rückschritte ab.

> **Kernaussage:** Ein ViewModel lässt sich ohne Gerät testen, wenn es seine Abhängigkeiten über den Konstruktor erhält.

## Zwei Orte, zwei Laufzeiten

| Ordner | Art | Läuft auf | Beispiele |
|---|---|---|---|
| `src/test` | Unit-Tests | JVM des Rechners | ViewModel, Mapping, Validator, Use Case; DAO und manche Screens mit Robolectric |
| `src/androidTest` | Android-Tests | Emulator oder Gerät | Compose-Screens, Navigation, Bildimport, Berechtigungen |

Unit-Tests sind schnell und brauchen kein Gerät. Wo eine Klasse Android braucht (Context, Room, Compose), simuliert **Robolectric** Android auf der JVM:

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonDaoTest { ... }
```

## Kurstests und Validierungstests

| Paket | Zweck |
|---|---|
| Kurstests, z. B. `ui/people/create_update/PersonEditorCourseTest` | Kurz, zum Lesen und Nachbauen |
| `validation/…` | Sichern die Musterlösung ab: Fehlerfälle, Cancellation, Grenzen, State Restoration |
| `di/KoinSetupTest` | Löst jedes ViewModel über Koin auf, siehe [Koin](Koin_ger.md) |

Für den Einstieg eignen sich die Kurstests. Die Validierungstests sind länger und prüfen Sonderfälle.

## Bausteine

| Baustein | Aufgabe | Beispiel |
|---|---|---|
| Fake | Einfache Ersatzimplementierung eines Interface | `FakePersonRepository` |
| Fixture | Baut das Testobjekt mit seinen Fakes | `EditorFixture` |
| `MainDispatcherRule` | Ersetzt `Dispatchers.Main` durch einen Test-Dispatcher | alle ViewModel-Tests |
| `runTest`, `runCurrent` | Steuern Coroutines im Test Schritt für Schritt | ViewModel-Tests |
| Turbine (`test`, `awaitItem`) | Prüft Werte eines Flow der Reihe nach | Effects, ReadModel |
| Gate (`CompletableDeferred`) | Hält einen Aufruf an, bis der Test ihn freigibt | Laden und Speichern in A5_10 |
| In-Memory-Datenbank | Echte Room-Datenbank ohne Datei | DAO-Tests |
| `MockWebServer` | HTTP-Server im Test | Webservices in A5_10 bis A5_12 |
| `createComposeRule` | Zeigt ein Composable im Test an | Screen-Tests |
| `StateRestorationTester` | Simuliert das Wiederherstellen von Saveable State | Navigation |

## Ein ViewModel testen

Ein Fake ersetzt das Repository. Der Test legt fest, was es liefert, und liest ab, was geschrieben wurde:

```kotlin
class FakePersonRepository : IPersonRepository {
   var findResult: Result<Person?> = Result.success(null)
   var createResult: Result<Unit> = Result.success(Unit)
   ...
   val created = mutableListOf<Person>()
   ...
}
```

Der Test prüft einen Ablauf vom Intent bis zum UiState:

```kotlin
@Test fun loadsAnExistingPerson() = runTest(main.testDispatcher) {
   val person = Person(id = "p1", firstName = "Ada", lastName = "Lovelace")
   _fixture.repository.findResult = Result.success(person)
   val editor = _fixture.open(id = person.id)

   assertEquals(EditorMode.Loading, editor.stateFlow.value.mode)
   runCurrent()
   assertEquals(EditorMode.Ready, editor.stateFlow.value.mode)
   assertEquals(person.toPersonForm(), editor.stateFlow.value.form)
}
```

Die `MainDispatcherRule` verwendet einen `StandardTestDispatcher`. Gestartete Coroutines warten, bis der Test `runCurrent()` aufruft. So ist der Zustand `Loading` prüfbar, bevor das Laden endet.

Effects prüft der Test mit Turbine:

```kotlin
editor.effects.test {
   editor.onIntent(PersonIntent.Save)
   assertTrue(awaitItem() is PersonEffect.ShowError)
   assertTrue(_fixture.repository.created.isEmpty())
   assertEquals(EditorMode.Ready, editor.stateFlow.value.mode)
}
```

## Wartezeiten und Gates

In A3_01 bis A4_01, A5_01 und A5_02 machen künstliche Wartezeiten das Laden sichtbar. Tests setzen sie auf null: `AppTiming(delayRead = 0, delayWrite = 0)`.

A5_10 hat keine künstlichen Wartezeiten. Ein Gate hält dort den Request an. Erst wenn der Test das Gate öffnet, liefert das ReadModel ein Ergebnis:

```kotlin
private val _gates = mutableListOf<CompletableDeferred<Result<List<PersonListItem>>>>()
private val _readModel = object : IPersonReadModel {
   override suspend fun selectListItems(): Result<List<PersonListItem>> =
      CompletableDeferred<Result<List<PersonListItem>>>().also { _gates += it }.await()
}
```

Kein Test hängt von einer Uhrzeit, einer Wartezeit oder einer Einstellung des Rechners ab.

## Einen Screen testen

Ein Screen ist zustandslos. Der Test übergibt einen UiState und sammelt die Intents:

```kotlin
compose.onNodeWithText("Could not load person").assertIsDisplayed()
compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()
compose.runOnIdle { assertEquals(PersonIntent.RetryLoad, intent) }
```

Texte aus Ressourcen holt der Test über `context.getString`. So läuft er auch mit einer anderen Sprache des Geräts.

## Tests ausführen

In einem App-Ordner:

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

Für alle Apps gibt es Skripte für Bash und PowerShell, siehe [scripts](../../scripts/readme_ger.md):

```bash
bash ./scripts/testDebugUnitTest.sh
ANDROID_SERIAL=emulator-5554 bash ./scripts/connectedDebugAndroidTest.sh
ANDROID_SERIAL=emulator-5554 bash ./scripts/runDebugChecks.sh
```

`runDebugChecks` baut alle Apps, führt danach alle Unit-Tests und alle Android-Tests aus und schreibt ein Protokoll.

## Regeln für Tests im Kurs

- Kommentare in Tests sind Englisch und kurz. Die Marker Given, When und Then bleiben stehen.
- Ein Test vergleicht nur, was er prüfen will. Zufällige Werte wie eine neue ID gehören nicht in den Vergleich.
- Ein Test räumt auf: `ViewModelStore.clear()`, `stopKoin()`, Datenbank schließen.

## Lernpfad

1. Lesen Sie `PersonEditorCourseTest` in A5_01. Welche Fakes verwendet die Fixture?
2. Entfernen Sie in einem Test `runCurrent()`. Welche Prüfung scheitert, und warum?
3. Schreiben Sie einen Test: Save ohne Vorname sendet `ShowError` und schreibt nichts.
4. Lesen Sie `PeopleReadValidationTest` in A5_10. Wie zeigt das Gate, dass ein neuer Abruf den alten ersetzt?
5. Lesen Sie `PersonScreenCourseTest`. Warum braucht der Test kein ViewModel?
