# Folientexte – 3.5 Navigation 3 mit Shared – Single-Backstack

> **Arbeitsstand:** Code-Ausschnitte mit Shared und A5_01_PeopleRoom3 abgeglichen (AP 11.7k, deutsche Kommentare). Abgleich mit A3_03 folgt nach dessen Umstellung. Die SVG-Grafiken (Folie 6 und 10) müssen neben dieser Markdown-Datei liegen.

Einordnung in Android-3-UI_Compose_M3_Navigation.pptx:
- Folien 164–183 (Idee, Konzepte, BackStack, NavKey, entryProvider, NavDisplay) bleiben.
- Dieser Block ersetzt die Folien 184–190 (AppNavEntryProvider, AppNavigation, BackStackOperations).
- Folien 191–206 (Programmlauf) bleiben; add()/remove() werden durch navigator.navigateTo()/navigateBack() ersetzt.
Referenzprojekt: A3_03_Navigation nach der Umstellung auf Shared.
Die Folien zeigen eine für A3_03 reduzierte Integration auf Basis von A5_01_PeopleRoom3. In A5_01 sendet das ViewModel nach Speichern oder Abbrechen den Effect Saved oder Cancelled an den Adapter. A3_03 und A4_01 verwenden bis zu ihrer Umstellung noch BackReason. A4_01 schließt vor der Navigation zusätzlich eine Bildsession ab. [Stand AP 10.2](SharedNavigationMigration10_2_ger.md)
Format je Folie: Titel · Label · Text (Stichpunkte) · Code/Grafik · Kernaussage (eigener Kasten) · ggf. Sprechernotiz.

---

## Folie 1 – Übersicht (Kapitelfolie anpassen)

**Titel:** 3. UI: Material Design 3 (M3), Effects, Navigation 3, Gestures

Zeile 3.5 im Inhaltsverzeichnis:
| 3.5 | Navigation 3 mit Shared (Single-Backstack) | Technik in Shared, Navigationsziele in der App |

---

## Folie 2 – Warum eine gemeinsame Navigation?

**Titel:** 3.5 Navigation – Shared: Warum eine gemeinsame Navigation? Label: A3_03_Navigation

**Text:**
- Ab A3_03: alle weiteren Projekte mit Navigation 3 → A3_04, A3_05, A5_01, A5_10, …
- Technik in jedem Projekt identisch:
  - Backstack anlegen, speichern, wiederherstellen
  - Backstack ändern: push (add) und pop (remove)
  - Prüfen, ob eine Navigation überhaupt erlaubt ist (Guard)
  - NavDisplay mit Decorators und Animationen (Forward, Back, Predictive Back)
- Unterschiedlich je Projekt: Navigationsziele (NavKeys), Screens und fachliche Verdrahtung
- Ohne Shared: Kopie in jedes Projekt → Abweichungen, Korrekturen in jedem Projekt nachziehen

> **Kernaussage:** Navigationstechnik ist in allen Apps gleich → einmal in Shared. Navigationsziele sind fachlich → bleiben in der App.


---

## Folie 3 – Aufgabenteilung Shared / App

**Titel:** 3.5 Navigation – Shared: Aufgabenteilung

| Shared (Technik) | App (Fachlichkeit) |
|---|---|
| Backstack halten, speichern, wiederherstellen | Navigationsziele: PeopleKey, PersonKey |
| Backstack ändern (push/pop) | Parameter der Ziele: personId, entryId |
| Guard: nur der aktive Visit navigiert | entryProvider: NavKey → Adapter/Screen |
| NavDisplay, Decorators, Animationen | ViewModels, Snackbar, Callbacks |
| PopReason (SAVE, CANCEL) | Abschluss-Effects des Features (Saved, Cancelled) |

**Text:**
- Abhängigkeit nur in eine Richtung: App → Shared
- Shared: keine Kenntnis von PeopleKey, PersonKey, Person, ViewModels
- App: keine direkten Backstack-Operationen, nur Aufrufe des Navigators

> **Kernaussage:** Shared kennt keine App-Typen. Die App ändert den Backstack nie selbst.


---

## Folie 4 – Projektstruktur Shared

**Titel:** 3.5 Navigation – Shared: Package ui/navigation Label: Shared

Grafik (Baum):
```text
shared/ui/navigation
├── BackStackOperations.kt      internal: add, remove, Logging
├── NavigationAnimations.kt     Forward, Back, Predictive Back
├── PopReason.kt                SAVE, CANCEL
├── single/                     ← jetzt
│   ├── SingleNavigationState.kt
│   ├── SingleNavigator.kt
│   └── SingleNavDisplay.kt
└── multiple/                   ← später: Bottom Navigation
```

**Text:**
- Gemeinsame Teile: von single und multiple genutzt
- single: genau ein Backstack (People → Person)
- multiple: ein Backstack je Tab der Bottom Navigation (3.5 BottomNavigation, A5_02, A5_11)
- single und multiple bewusst getrennt: keine gemeinsame Basisklasse, kein gemeinsames Interface
- add/remove sind internal → von außerhalb Shared nicht aufrufbar

> **Kernaussage:** Für eine App mit einem Backstack genügen drei Bausteine aus `single/`: zwei Klassen und eine Composable-Funktion.


---

## Folie 5 – Projektstruktur App

**Titel:** 3.5 Navigation – Shared: Was bleibt in der App? Label: A3_03_Navigation

Grafik (Baum):
```text
A3_03_Navigation/ui/navigation
├── NavigationKeys.kt        PeopleKey, PersonKey
└── comp/
    └── AppNavigation.kt     State, Navigator, entryProvider, SingleNavDisplay
```

**Text:**
- NavigationKeys.kt: welche Ziele gibt es, welche Parameter haben sie?
- AppNavigation.kt: Verdrahtung
  - NavigationState und Navigator erzeugen
  - zu jedem NavKey den passenden Adapter liefern (entryProvider)
  - Callbacks der Adapter mit dem Navigator verbinden
  - SingleNavDisplay aufrufen
- Nicht mehr in der App: Backstack-Operationen, Guards, Animationen, PopReason

> **Kernaussage:** Die app-spezifische Navigationskonfiguration besteht aus zwei Dateien: Ziele und Verdrahtung.


---

## Folie 6 – Drei Bausteine: State, Navigator, Display

**Titel:** 3.5 Navigation – Shared: State, Navigator, Display

![Architektur: State, Navigator und Display](SingleNavigation_Architecture.svg)

**Text:**
- SingleNavigationState – hält den Backstack → Was ist?
  - Backstack, PopReason, isActive(key)
- SingleNavigator – ändert den Backstack → Was soll passieren?
  - navigateTo, navigateBack, onSystemBack
- SingleNavDisplay – stellt die Navigation dar → Was wird angezeigt?
  - NavDisplay, Decorators, Animationen
- Gleiches Muster wie UDF/MVI: Zustand und Änderung getrennt, Anzeige beobachtet nur

> **Kernaussage:** State hält – Navigator ändert – Display zeigt.


---

## Folie 7 – SingleNavigationState (Code)

**Titel:** 3.5 Navigation – Shared: SingleNavigationState Label: Shared

```kotlin
@Stable
class SingleNavigationState internal constructor(
   internal val mutableBackStack: MutableList<NavKey>,
) {
   // Die Backstack-Ansicht bleibt reaktiv und erlaubt über die öffentliche
   // API keine Änderungen.
   val backStack: List<NavKey> =
      Collections.unmodifiableList(mutableBackStack)

   var popReason by mutableStateOf(PopReason.CANCEL)
      internal set

   fun isActive(key: NavKey): Boolean =
      backStack.lastOrNull() == key
}

@Composable
fun rememberSingleNavigationState(
   startKey: NavKey,
): SingleNavigationState {
   val backStack = rememberNavBackStack(startKey)
   return remember(backStack) {
      SingleNavigationState(mutableBackStack = backStack)
   }
}
```

**Text (neben dem Code):**
- rememberSingleNavigationState(startKey): Einstieg für die App
- rememberNavBackStack: speicherbarer Backstack aus Navigation 3
- startKey = Root; initialisiert den Backstack, sofern kein gespeicherter Zustand wiederhergestellt wird
- Rotation: Der Backstack kann aus dem gespeicherten Zustand wiederhergestellt werden.

> **Kernaussage:** Der State entsteht je Navigationsinstanz. Der speicherbare Backstack kann nach Konfigurationsänderungen wiederhergestellt werden.


---

## Folie 8 – SingleNavigationState: Kapselung mit internal

**Titel:** 3.5 Navigation – Shared: Kapselung mit internal

**Text:**
- mutableBackStack: internal
  - nur Code im Modul Shared darf den Backstack ändern
  - App sieht diese Property nicht
- backStack: schreibgeschützte Live-Ansicht
  - Collections.unmodifiableList → kein add(), kein removeLast() von außen
  - weiterhin reaktiv: Änderung → Rekomposition von NavDisplay
- popReason: Setter internal
  - wählt die Back-Animation (SAVE oder CANCEL)
  - der Setter ist innerhalb des Shared-Moduls zugänglich; der Navigator übernimmt das Setzen
- internal constructor
  - App erzeugt den State nur über rememberSingleNavigationState
- isActive(key)
  - true, wenn key der oberste Eintrag ist → aktiver Entry

> **Kernaussage:** Die öffentliche API kapselt die Stack-Mutation: Die App verwendet den Navigator. Die Live-Ansicht verhindert direkte Änderungen auch zur Laufzeit.


**Sprechernotiz:** Hätte die App direkten Zugriff auf die MutableList, könnte jeder Callback beliebig push/pop ausführen.


---

## Folie 9 – SingleNavigator (Code)

**Titel:** 3.5 Navigation – Shared: SingleNavigator Label: Shared

```kotlin
class SingleNavigator(
   private val navigationState: SingleNavigationState,
) {
   fun navigateTo(from: NavKey, destination: NavKey): Boolean {
      if (!navigationState.isActive(from)) return false
      add(destination, navigationState.mutableBackStack)
      return true
   }

   fun navigateBack(
      from: NavKey,
      reason: PopReason = PopReason.CANCEL,
   ): Boolean {
      val stack = navigationState.mutableBackStack
      if (!navigationState.isActive(from) || stack.size <= 1) return false
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   fun onSystemBack(): Boolean {
      val from = navigationState.backStack.lastOrNull() ?: return false
      return navigateBack(from = from, reason = PopReason.CANCEL)
   }
}
```

**Hinweis:** Gekürzt – die Methode `logStack(operation)` (nur Logging des Backstacks, verwendet auf Folie 14) ist nicht dargestellt.

**Text (neben dem Code):**
- navigateTo(from, destination)
  - Guard: from aktiv? → destination hinten anfügen (push)
- navigateBack(from, reason)
  - Guard: from aktiv und nicht Root? → popReason setzen, obersten Eintrag entfernen (pop)
  - Reihenfolge: erst popReason, dann pop → richtige Animation
- onSystemBack()
  - System Back / Predictive Back → wie Cancel vom obersten Eintrag
  - false am Root → Pop abgelehnt, Root bleibt; Back geht an Android (siehe Folie 13)
- Rückgabe Boolean: true = ausgeführt, false = abgelehnt
- Keine Compose-Funktion, kein Zugriff auf ViewModels oder Daten

> **Kernaussage:** Alle Änderungen am Backstack laufen über drei Methoden des Navigators.


---

## Folie 10 – Guard: Nur der aktive Visit navigiert

**Titel:** 3.5 Navigation – Shared: Guard – warum der Parameter from?

![Guard und Visit-Identität](SingleNavigation_VisitGuard.svg)

**Text:**
- Jeder Aufruf nennt seinen Absender: from = key des aufrufenden Entries
- Navigator führt nur aus, wenn from der oberste Eintrag ist
- Abgefangene Fehlersituationen:
  - Doppelklick auf PersonCard
    - erster Klick: PeopleKey aktiv → PersonKey wird gepusht
    - zweiter Klick: from = PeopleKey, oben liegt PersonKey → ignoriert
  - Verspäteter Effect
    - Save-Effect kommt an, Nutzer ist bereits mit Back zurück → ignoriert
  - Root schützen
    - navigateBack am Root (size ≤ 1) → abgelehnt, Root bleibt
- Aktiv bedeutet oberster Entry, nicht zwingend einziger sichtbarer Screen.
- Prüfung zum Ausführungszeitpunkt, nicht beim Erzeugen des Callbacks

> **Kernaussage:** Ein Callback darf nur navigieren, wenn sein Entry zum Ausführungszeitpunkt aktiv ist. Die Prüfung steht einmal zentral im Navigator.


**Sprechernotiz:** Ohne Navigator müsste jede App diese Prüfung (backStack.lastOrNull() == from) selbst in jeden Callback schreiben, siehe Folie 17.


---

## Folie 11 – NavKeys der App: Ziel und Visit

**Titel:** 3.5 Navigation – Shared: NavigationKeys der App Label: A3_03_Navigation

```kotlin
@Serializable
data object PeopleKey : NavKey

@Serializable
data class PersonKey(
   val personId: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey
```

**Text:**
- PeopleKey: Root des Backstacks, keine Parameter → data object
- PersonKey: ein Ziel für zwei Fälle
  - personId = null → Create (neue Person)
  - personId = "…" → Detail (vorhandene Person bearbeiten)
- entryId: unterscheidet Besuche (Visits)
  - dieselbe Person zweimal geöffnet → zwei verschiedene Keys
  - Guard vergleicht den vollständigen Key inkl. entryId
  - Callback eines alten Visits wirkt nicht auf einen neuen Visit
- @Serializable: Backstack wird gespeichert → alle Keys serialisierbar

> **Kernaussage:** Ein NavKey beschreibt Ziel und Parameter. Die entryId macht jeden Besuch eines PersonKey eindeutig.


---

## Folie 12 – SingleNavDisplay (Code)

**Titel:** 3.5 Navigation – Shared: SingleNavDisplay Label: Shared

```kotlin
@Composable
fun SingleNavDisplay(
   navState: SingleNavigationState,
   onSystemBack: () -> Boolean,
   animationDuration: Int,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProvider: (NavKey) -> NavEntry<NavKey>,
) {
   val animations = remember(animationDuration) {
      NavigationAnimations(animationDuration)
   }
   val activity = LocalActivity.current

   NavDisplay(
      backStack = navState.backStack,
      modifier = modifier,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = entryProvider,
      onBack = { if (!onSystemBack()) activity?.finish() },
      transitionSpec = animations.enterTransitionSpec,
      popTransitionSpec = animations.popTransitionSpec(navState.popReason),
      predictivePopTransitionSpec = animations.predictivePopTransitionSpec,
   )
}
```

**Text (neben dem Code):**
- Parameter von der App:
  - navState → was angezeigt wird
  - onSystemBack → wer Back verarbeitet (Navigator)
  - animationDuration → Dauer der Übergänge
  - entryProvider → welcher Screen zu welchem Key gehört
- Alles andere festgelegt in Shared

> **Kernaussage:** SingleNavDisplay ist ein vorkonfiguriertes NavDisplay. Die App übergibt vier erforderliche Parameter und optional einen Modifier.


---

## Folie 13 – SingleNavDisplay: Was übernommen wird

**Titel:** 3.5 Navigation – Shared: Was SingleNavDisplay übernimmt

**Text:**
- NavDisplay (bekannt aus Folie 180)
  - beobachtet backStack; in diesem Single-Backstack-Beispiel wird der oberste Entry dargestellt (während Übergängen ggf. mehrere)
- Decorators: ergänzen jeden Entry um Infrastruktur
  - SaveableStateHolder → rememberSaveable-Zustand je Entry
  - ViewModelStore → eigene ViewModels je Entry, z. B. PersonViewModel je Visit
  - Entry wird entfernt → ViewModel wird freigegeben (onCleared)
- onBack
  - System Back → Navigator (onSystemBack)
  - Am Root: NavDisplay hat keine Vorgängerszene → Back geht an Android → reguläres Activity-Back
  - activity?.finish() nur als Fallback, falls onBack am Root doch aufgerufen wird und der Navigator false liefert
- Animationen aus NavigationAnimations (Folien 226–229)
  - Forward: transitionSpec
  - Back: popTransitionSpec abhängig von popReason (SAVE / CANCEL)
  - Predictive Back: predictivePopTransitionSpec

> **Kernaussage:** Decorators, Back-Verhalten und Animationen sind in allen Apps gleich und deshalb in Shared festgelegt.


---

## Folie 14 – AppNavigation (1): State und Navigator

**Titel:** 3.5 Navigation – Shared: AppNavigation (1) Label: A3_03_Navigation

```kotlin
@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val strings = koinInject<IStringProvider>()
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }
   // Das ViewModel der Liste liegt oberhalb der Entries. So bleibt es während
   // eines Editor-Visits erhalten.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Liste und Editor teilen diesen Zustand. Eine Meldung übersteht so den
   // Wechsel zwischen beiden.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )
   LaunchedEffect(navigator) { navigator.logStack("initial") }
   ...
```

**Text:**
- rememberSingleNavigationState(PeopleKey) → Backstack mit Root PeopleKey
- remember(navigationState) { SingleNavigator(…) } → ein Navigator je State
- Shared liefert: Backstack, PopReason, Guards
- App behält: PeopleViewModel, SnackbarHostState, SnackbarController
- logStack("initial") → Logcat zeigt Start- bzw. wiederhergestellten Backstack

> **Kernaussage:** Zwei Initialisierungen erzeugen State und Navigator. Fachliche Objekte bleiben in der App.


---

## Folie 15 – AppNavigation (2): entryProvider

**Titel:** 3.5 Navigation – Shared: AppNavigation (2) Label: A3_03_Navigation

```kotlin
   val provider = entryProvider<NavKey> {
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onNavigateTo = { personId ->
               navigator.navigateTo(
                  from = key,
                  destination = PersonKey(personId = personId),
               )
            },
         )
      }
      entry<PersonKey> { key ->
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }
         PersonAdapter(
            viewModel = personViewModel,
            ...
            isActiveDestination = navigationState.isActive(key),
            onSaved = { fullName ->
               // Siehe Folie 16.
               ...
            },
            onCancelled = {
               navigator.navigateBack(from = key, reason = PopReason.CANCEL)
            },
            ...
         )
      }
   }
```

**Text:**
- entry<PeopleKey> / entry<PersonKey>: Zuordnung NavKey → Adapter
- Jeder Entry übergibt seinen eigenen key als from → Guard im Navigator
- PersonViewModel mit personId aus dem Key, im ViewModelStore des Entries
- isActiveDestination: nur der aktive Adapter zeigt seinen SnackbarHost
- Adapter kennen den Navigator nicht, nur Callbacks (onNavigateTo, onSaved, onCancelled)

> **Kernaussage:** Der entryProvider verbindet NavKeys mit Adaptern und Adapter-Callbacks mit dem Navigator.


---

## Folie 16 – AppNavigation (3): Display und Abschluss-Effects

**Titel:** 3.5 Navigation – Shared: AppNavigation (3) Label: A3_03_Navigation

```kotlin
   SingleNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
      entryProvider = provider,
   )
}
```

Ausschnitt aus `entry<PersonKey>`:

```kotlin
onSaved = { fullName ->
   // Ist dieser Visit nicht mehr aktiv, liefert navigateBack false.
   // Dann erscheint auch keine Meldung.
   if (navigator.navigateBack(from = key, reason = PopReason.SAVE)) {
      snackbarController.showMessage(
         strings.getString(R.string.message_person_saved, fullName),
      )
   }
},
onCancelled = {
   navigator.navigateBack(from = key, reason = PopReason.CANCEL)
},
```

**Text:**
- SingleNavDisplay: State, System Back, Animationsdauer, entryProvider
- Saved und Cancelled: fachliche Abschluss-Effects des Editors (PersonEffect)
  - Saved bringt den Namen für die Meldung mit
- PopReason: gehört zu Shared, wählt nur die Animation
- Shared darf keine Feature-Typen kennen → sonst Abhängigkeit Shared → App
- Übersetzung an genau einer Stelle: AppNavigation
- navigateBack liefert true → erst dann erscheint die Meldung auf der Liste

> **Kernaussage:** Das ViewModel sendet Saved oder Cancelled als Effect. AppNavigation übersetzt ihn in einen PopReason und navigiert zurück.


---

## Folie 17 – Ohne und mit Navigator

**Titel:** 3.5 Navigation – Shared: Was der Navigator der App abnimmt Label: A3_03_Navigation

Links (ohne Navigator, jede App müsste es selbst schreiben):
```kotlin
onNavigateTo = { personId ->
   if (backStack.lastOrNull() == key)
      backStack.add(PersonKey(personId))
},
onCancelled = {
   if (backStack.lastOrNull() == key &&
       backStack.size > 1) {
      currentPopReason = PopReason.CANCEL
      backStack.removeLastOrNull()
   }
},
```

Rechts (mit SingleNavigator):
```kotlin
onNavigateTo = { personId ->
   navigator.navigateTo(
      from = key,
      destination = PersonKey(personId),
   )
},
onCancelled = {
   navigator.navigateBack(
      from = key,
      reason = PopReason.CANCEL,
   )
},
```

**Text:**
- Links: Guard, Root-Schutz, PopReason, Stack-Operation in jedem Callback
- Rechts: nur Absender, Ziel bzw. Grund
- Fehlerquelle links: einen Guard vergessen → Doppelnavigation

> **Kernaussage:** Die App sagt, was passieren soll. Shared entscheidet, ob und wie.


---

## Folie 18 – Programmlauf Forward

**Titel:** 3.5 Navigation – Shared: Programmlauf PeopleScreen → PersonScreen Label: A3_03_Navigation

```text
PeopleScreen          Klick auf PersonCard (Event)
   ↓
PeopleAdapter         PeopleIntent.Detail(personId)
   ↓
PeopleViewModel       PeopleEffect.NavigateTo(personId)
   ↓
PeopleAdapter         EffectHandler → onNavigateTo(personId)
   ↓
AppNavigation         navigator.navigateTo(from = PeopleKey, destination = PersonKey(personId = personId))
   ↓
SingleNavigator       Guard: PeopleKey aktiv? → add()
   ↓
SingleNavDisplay      Backstack geändert → Rekomposition, transitionSpec
```

**Text:**
- Event → Intent → Effect: wie in 3.4 EffectHandling
- Navigation ist ein Effect: ViewModel sagt wohin, nicht wie
- Neu: AppNavigation ruft den Navigator, nicht mehr den Backstack direkt
- Ergebnis: Backstack [PeopleKey, PersonKey(id)]

> **Kernaussage:** Das ViewModel kennt weder Backstack noch Navigator. Es meldet nur den Wunsch als Effect.


---

## Folie 19 – Programmlauf Back

**Titel:** 3.5 Navigation – Shared: Programmlauf PersonScreen → PeopleScreen Label: A3_03_Navigation

```text
Speichern / Abbrechen (fachliches Back):
PersonViewModel   PersonEffect.Saved(fullName)  |  PersonEffect.Cancelled
   ↓
PersonAdapter     EffectHandler → onSaved(fullName)  |  onCancelled()
   ↓
AppNavigation     navigateBack(from = key, reason = PopReason.SAVE  |  PopReason.CANCEL)
   ↓
SingleNavigator   Guard → popReason setzen → remove() → true
   ↓
SingleNavDisplay  popTransitionSpec(SAVE  |  CANCEL)
AppNavigation     nach Saved und true: Snackbar „gespeichert“

System Back im Editor:
NavigationBackHandler (PersonAdapter) → PersonIntent.Cancel
   → weiter wie Abbrechen, während Saving ohne Wirkung

System Back ohne eigenen Handler, z. B. auf der Liste:
NavDisplay.onBack → navigator.onSystemBack()
   → navigateBack(oberster Key, CANCEL)
   → am Root: Back geht an Android (reguläres Activity-Back),
     finish() nur als Fallback
```

**Text:**
- Save: erst speichern, dann Effect Saved → Save-Animation und Meldung
- Cancel / System Back: Effect Cancelled → Cancel-Animation, Room bleibt unverändert
- Schlägt Save fehl: ShowError statt Saved → der Editor bleibt offen
- PersonKey wird entfernt → ViewModelStore des Entries → PersonViewModel freigegeben
- Am Root: Navigator lehnt den Pop ab, NavDisplay gibt Back an Android ab → reguläres Activity-Back; finish() nur als Fallback

> **Kernaussage:** Fachliches Back und System Back enden beide im Navigator. Nur der PopReason unterscheidet die Animation.


**Sprechernotiz:** In A5_01 fängt der Editor System Back selbst ab (`NavigationBackHandler` → `PersonIntent.Cancel`). So kann Back den Visit nicht schließen, solange Room noch schreibt. Der Weg führt über `Cancelled` und `navigateBack()`, nicht über `NavDisplay.onBack`. A4_01 verwendet noch die frühere Fassung mit Bildsession. In A3_03 schließt System Back direkt über `NavDisplay.onBack` → `onSystemBack()`, außer während des Speicherns.


---

## Folie 20 – Zusammenfassung

**Titel:** 3.5 Navigation – Shared: Merksätze

**Text:**
- Navigationstechnik einmal in Shared, Navigationsziele in der App
- State hält – Navigator ändert – Display zeigt
- Backstack von außen nur lesbar → Änderungen nur über den Navigator
- Jeder Navigationswunsch nennt seinen Absender (from) → nur der aktive Visit navigiert
- entryId macht jeden PersonKey-Visit eindeutig
- Abschluss-Effects (Saved, Cancelled) → PopReason (SAVE, CANCEL) in AppNavigation
- ViewModel meldet Navigation als Effect, kennt keinen Navigator
- Später: dieselbe Navigation in A5_01 (Room) und A5_10 (Retrofit) → unabhängig von der Datenquelle
Ausblick: Bottom Navigation mit mehreren Backstacks: gleiches Prinzip mit MultiNavigationState, MultiNavigator, MultiNavDisplay.

### Lernziele

Nach diesem Abschnitt können Studierende:

- die Verantwortlichkeiten von AppNavigation, State, Navigator und Display erklären;
- einen Single-Backstack über typisierte NavKeys konfigurieren;
- Guard, Root-Schutz und Visit-Identität anhand eines Beispiels erläutern;
- fachliche Navigationseffekte über Adapter und Callbacks mit dem Navigator verbinden;
- Forward-, Back- und Predictive-Back-Verhalten unterscheiden.

### Redaktionelle Prüfpunkte vor Freigabe

- Code mit A3_03_Navigation abgleichen, sobald die Umstellung auf Shared abgeschlossen ist.
- Verhalten am Root (Activity-Back, finish()-Fallback) und Predictive Back mit der eingesetzten Navigation-3-Version testen.
- Prüfen, wann Entry-ViewModels nach Übergangsanimationen freigegeben werden.
- Einordnung und Foliennummern der PowerPoint nach Einfügen des erweiterten Blocks aktualisieren.
- Terminologie: Entry = Backstack-Eintrag, Visit = konkreter Besuch, Guard = Zulässigkeitsprüfung; aktiv ist der oberste Entry.
