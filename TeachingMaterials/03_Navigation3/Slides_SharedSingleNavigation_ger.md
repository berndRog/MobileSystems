# Folientexte – 3.5 Navigation 3 mit Shared (Single-Backstack)

Einordnung in Android-3-UI_Compose_M3_Navigation.pptx:
- Folien 164–183 (Idee, Konzepte, BackStack, NavKey, entryProvider, NavDisplay) bleiben.
- Dieser Block ersetzt die Folien 184–190 (AppNavEntryProvider, AppNavigation, BackStackOperations).
- Folien 191–206 (Programmlauf) bleiben; add()/remove() werden durch navigator.navigateTo()/navigateBack() ersetzt.

Referenzprojekt: A3_03_Navigation **nach** der Umstellung auf Shared.
Die Folien zeigen eine für A3_03 reduzierte Integration auf Basis von A5_01_PeopleRoom3. Seit AP 10.2 verwendet A4_01 dieselben App-Keys und dieselbe AppNavigation wie A5_01. Dort sind auch Swipe-Bestätigung und Bildbearbeitung enthalten. [Stand AP 10.2](SharedNavigationMigration10_2_ger.md)

Format je Folie: **Titel** · Label · Text (Stichpunkte) · Code/Grafik · **Kernaussage** (eigener Kasten) · ggf. Sprechernotiz.

---

## Folie 1 – Übersicht (Kapitelfolie anpassen)

**Titel:** 3. UI: Material Design 3 (M3), Effects, Navigation 3, Gestures

Zeile 3.5 im Inhaltsverzeichnis:

| 3.5 | Navigation 3 mit Shared (Single-Backstack) | Technik in Shared, Navigationsziele in der App |

---

## Folie 2 – Warum eine gemeinsame Navigation?

**Titel:** 3.5 Navigation – Shared: Warum eine gemeinsame Navigation?
**Label:** A3_03_Navigation

**Text:**
- Ab A3_03: alle weiteren Projekte mit Navigation 3 → A3_04, A3_05, A5_01, A5_10, …
- Technik in jedem Projekt identisch:
  - Backstack anlegen, speichern, wiederherstellen
  - Backstack ändern: push (add) und pop (remove)
  - Prüfen, ob eine Navigation überhaupt erlaubt ist (Guard)
  - NavDisplay mit Decorators und Animationen (Forward, Back, Predictive Back)
- Unterschiedlich je Projekt: nur die Navigationsziele (NavKeys) und die zugehörigen Screens
- Ohne Shared: Kopie in jedes Projekt → Abweichungen, Korrekturen in jedem Projekt nachziehen

**Kernaussage:** Navigationstechnik ist in allen Apps gleich → einmal in Shared. Navigationsziele sind fachlich → bleiben in der App.

---

## Folie 3 – Aufgabenteilung Shared / App

**Titel:** 3.5 Navigation – Shared: Aufgabenteilung

| Shared (Technik) | App (Fachlichkeit) |
|---|---|
| Backstack halten, speichern, wiederherstellen | Navigationsziele: PeopleKey, PersonKey |
| Backstack ändern (push/pop) | Parameter der Ziele: personId, entryId |
| Guard: nur der aktive Visit navigiert | entryProvider: NavKey → Adapter/Screen |
| NavDisplay, Decorators, Animationen | ViewModels, Snackbar, Callbacks |
| PopReason (SAVE, CANCEL) | BackReason des Features (Save, Cancel) |

**Text:**
- Abhängigkeit nur in eine Richtung: App → Shared
- Shared: keine Kenntnis von PeopleKey, PersonKey, Person, ViewModels
- App: keine direkten Backstack-Operationen, nur Aufrufe des Navigators

**Kernaussage:** Shared kennt keine App-Typen. Die App ändert den Backstack nie selbst.

---

## Folie 4 – Projektstruktur Shared

**Titel:** 3.5 Navigation – Shared: Package ui/navigation
**Label:** Shared

**Grafik (Baum):**
```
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

**Kernaussage:** Für eine App mit einem Backstack genügen drei Klassen aus single/.

---

## Folie 5 – Projektstruktur App

**Titel:** 3.5 Navigation – Shared: Was bleibt in der App?
**Label:** A3_03_Navigation

**Grafik (Baum):**
```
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

**Kernaussage:** In der App stehen nur noch zwei Dateien zur Navigation: Ziele und Verdrahtung.

---

## Folie 6 – Drei Bausteine: State, Navigator, Display

**Titel:** 3.5 Navigation – Shared: State, Navigator, Display

**Grafik:**
```
AppNavigation (App)
   │ erzeugt
   ├─► SingleNavigationState ◄── liest ── SingleNavDisplay ─► NavDisplay
   │          ▲
   │          │ ändert
   └─► SingleNavigator ◄── Callbacks aus den Adaptern
```

**Text:**
- **SingleNavigationState** – hält den Backstack → *Was ist?*
  - Backstack, PopReason, isActive(key)
- **SingleNavigator** – ändert den Backstack → *Was soll passieren?*
  - navigateTo, navigateBack, onSystemBack
- **SingleNavDisplay** – zeigt den obersten Eintrag → *Wie sieht es aus?*
  - NavDisplay, Decorators, Animationen
- Gleiches Muster wie UDF/MVI: Zustand und Änderung getrennt, Anzeige beobachtet nur

**Kernaussage:** State hält – Navigator ändert – Display zeigt.

---

## Folie 7 – SingleNavigationState (Code)

**Titel:** 3.5 Navigation – Shared: SingleNavigationState
**Label:** Shared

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
- startKey = Root, nur beim allerersten Start verwendet
- Rotation: Backstack wird wiederhergestellt, nicht neu erzeugt

**Kernaussage:** Der State entsteht einmal pro App über eine remember-Funktion und überlebt Konfigurationsänderungen.

---

## Folie 8 – SingleNavigationState: Kapselung mit internal

**Titel:** 3.5 Navigation – Shared: Kapselung mit internal

**Text:**
- **mutableBackStack: internal**
  - nur Code im Modul Shared darf den Backstack ändern
  - App sieht diese Property nicht
- **backStack: schreibgeschützte Live-Ansicht**
  - Collections.unmodifiableList → kein add(), kein removeLast() von außen
  - weiterhin reaktiv: Änderung → Rekomposition von NavDisplay
- **popReason: Setter internal**
  - wählt die Back-Animation (SAVE oder CANCEL)
  - nur der Navigator setzt ihn
- **internal constructor**
  - App erzeugt den State nur über rememberSingleNavigationState
- **isActive(key)**
  - true, wenn key der oberste Eintrag ist → gerade sichtbar

**Kernaussage:** Der Compiler verhindert, dass die App am Navigator vorbei navigiert.

**Sprechernotiz:** Hätte die App direkten Zugriff auf die MutableList, könnte jeder Callback beliebig push/pop ausführen.

---

## Folie 9 – SingleNavigator (Code)

**Titel:** 3.5 Navigation – Shared: SingleNavigator
**Label:** Shared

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

**Text (neben dem Code):**
- **navigateTo(from, destination)**
  - Guard: from aktiv? → destination hinten anfügen (push)
- **navigateBack(from, reason)**
  - Guard: from aktiv und nicht Root? → popReason setzen, obersten Eintrag entfernen (pop)
  - Reihenfolge: erst popReason, dann pop → richtige Animation
- **onSystemBack()**
  - System Back / Predictive Back → wie Cancel vom obersten Eintrag
  - false am Root → Display beendet die Activity
- Rückgabe Boolean: true = ausgeführt, false = abgelehnt
- Keine Compose-Funktion, kein Zugriff auf ViewModels oder Daten

**Kernaussage:** Alle Änderungen am Backstack laufen über drei Methoden des Navigators.

---

## Folie 10 – Guard: Nur der aktive Visit navigiert

**Titel:** 3.5 Navigation – Shared: Guard – warum der Parameter from?

**Text:**
- Jeder Aufruf nennt seinen Absender: from = key des aufrufenden Entries
- Navigator führt nur aus, wenn from der oberste Eintrag ist
- Abgefangene Fehlersituationen:
  - **Doppelklick auf PersonCard**
    - 1. Klick: PeopleKey aktiv → PersonKey wird gepusht
    - 2. Klick: from = PeopleKey, oben liegt PersonKey → ignoriert
  - **Verspäteter Effect**
    - Save-Effect kommt an, Nutzer ist bereits mit Back zurück → ignoriert
  - **Root schützen**
    - navigateBack am Root (size ≤ 1) → abgelehnt, Root bleibt
- Prüfung zum Ausführungszeitpunkt, nicht beim Erzeugen des Callbacks

**Kernaussage:** Ein Callback darf nur navigieren, wenn sein Screen gerade sichtbar ist. Die Prüfung steht einmal zentral im Navigator.

**Sprechernotiz:** Ohne Navigator müsste jede App diese Prüfung (backStack.lastOrNull() == from) selbst in jeden Callback schreiben, siehe Folie 17.

---

## Folie 11 – NavKeys der App: Ziel und Visit

**Titel:** 3.5 Navigation – Shared: NavigationKeys der App
**Label:** A3_03_Navigation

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
- **PeopleKey**: Root des Backstacks, keine Parameter → data object
- **PersonKey**: ein Ziel für zwei Fälle
  - personId = null → Create (neue Person)
  - personId = "…" → Detail (vorhandene Person bearbeiten)
- **entryId**: unterscheidet Besuche (Visits)
  - dieselbe Person zweimal geöffnet → zwei verschiedene Keys
  - Guard vergleicht den vollständigen Key inkl. entryId
  - Callback eines alten Visits wirkt nicht auf einen neuen Visit
- **@Serializable**: Backstack wird gespeichert → alle Keys serialisierbar

**Kernaussage:** Ein NavKey beschreibt Ziel und Parameter. Die entryId macht jeden Besuch eindeutig.

---

## Folie 12 – SingleNavDisplay (Code)

**Titel:** 3.5 Navigation – Shared: SingleNavDisplay
**Label:** Shared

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

**Kernaussage:** SingleNavDisplay ist ein vorkonfiguriertes NavDisplay. Die App übergibt nur noch vier Dinge.

---

## Folie 13 – SingleNavDisplay: Was übernommen wird

**Titel:** 3.5 Navigation – Shared: Was SingleNavDisplay übernimmt

**Text:**
- **NavDisplay** (bekannt aus Folie 180)
  - beobachtet backStack, zeigt obersten Eintrag
- **Decorators**: ergänzen jeden Entry um Infrastruktur
  - SaveableStateHolder → rememberSaveable-Zustand je Entry
  - ViewModelStore → eigene ViewModels je Entry, z. B. PersonViewModel je Visit
  - Entry wird entfernt → ViewModel wird freigegeben (onCleared)
- **onBack**
  - System Back → Navigator (onSystemBack)
  - Navigator liefert false (Root) → Activity beenden
- **Animationen** aus NavigationAnimations (Folien 226–229)
  - Forward: transitionSpec
  - Back: popTransitionSpec abhängig von popReason (SAVE / CANCEL)
  - Predictive Back: predictivePopTransitionSpec

**Kernaussage:** Decorators, Back-Verhalten und Animationen sind in allen Apps gleich und deshalb in Shared festgelegt.

---

## Folie 14 – AppNavigation (1): State und Navigator

**Titel:** 3.5 Navigation – Shared: AppNavigation (1)
**Label:** A3_03_Navigation

```kotlin
@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }
   // Das Listen-ViewModel liegt oberhalb der Entries.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel
   // zwischen Liste und Editor erhalten.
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

**Kernaussage:** Zwei Zeilen erzeugen die komplette Navigationstechnik. Fachliche Objekte bleiben in der App.

---

## Folie 15 – AppNavigation (2): entryProvider

**Titel:** 3.5 Navigation – Shared: AppNavigation (2)
**Label:** A3_03_Navigation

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
            onNavigateBack = { reason ->
               navigator.navigateBack(
                  from = key,
                  reason = reason.toPopReason(),
               )
            },
         )
      }
   }
```

**Text:**
- entry<PeopleKey> / entry<PersonKey>: Zuordnung NavKey → Adapter
- Jeder Entry übergibt seinen eigenen key als from → Guard im Navigator
- PersonViewModel mit personId aus dem Key, im ViewModelStore des Entries
- isActiveDestination: nur der sichtbare Adapter zeigt seinen SnackbarHost
- Adapter kennen den Navigator nicht, nur Callbacks (onNavigateTo, onNavigateBack)

**Kernaussage:** Der entryProvider verbindet NavKeys mit Adaptern und Adapter-Callbacks mit dem Navigator.

---

## Folie 16 – AppNavigation (3): Display und BackReason

**Titel:** 3.5 Navigation – Shared: AppNavigation (3)
**Label:** A3_03_Navigation

```kotlin
   SingleNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
      entryProvider = provider,
   )
}

private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}
```

**Text:**
- SingleNavDisplay: State, System Back, Animationsdauer, entryProvider
- **Warum zwei Enums?**
  - BackReason: gehört zum Feature Person (PersonEffect.NavigateBack)
  - PopReason: gehört zu Shared, wählt nur die Animation
  - Shared darf keine Feature-Typen kennen → sonst Abhängigkeit Shared → App
- Übersetzung an genau einer Stelle: AppNavigation

**Kernaussage:** Fachliche Typen werden an der Grenze zu Shared in technische Typen übersetzt.

---

## Folie 17 – Ohne und mit Navigator

**Titel:** 3.5 Navigation – Shared: Was der Navigator der App abnimmt
**Label:** A3_03_Navigation

**Links (ohne Navigator, jede App müsste es selbst schreiben):**
```kotlin
onNavigateTo = { personId ->
   if (backStack.lastOrNull() == key)
      backStack.add(PersonKey(personId))
},
onNavigateBack = { reason ->
   if (backStack.lastOrNull() == key &&
       backStack.size > 1) {
      currentPopReason = reason.toPopReason()
      backStack.removeLastOrNull()
   }
},
```

**Rechts (mit SingleNavigator):**
```kotlin
onNavigateTo = { personId ->
   navigator.navigateTo(
      from = key,
      destination = PersonKey(personId),
   )
},
onNavigateBack = { reason ->
   navigator.navigateBack(
      from = key,
      reason = reason.toPopReason(),
   )
},
```

**Text:**
- Links: Guard, Root-Schutz, PopReason, Stack-Operation in jedem Callback
- Rechts: nur Absender, Ziel bzw. Grund
- Fehlerquelle links: einen Guard vergessen → Doppelnavigation

**Kernaussage:** Die App sagt, *was* passieren soll. Shared entscheidet, *ob* und *wie*.

---

## Folie 18 – Programmlauf Forward

**Titel:** 3.5 Navigation – Shared: Programmlauf PeopleScreen → PersonScreen
**Label:** A3_03_Navigation

```
PeopleScreen          Klick auf PersonCard (Event)
   ↓
PeopleAdapter         PeopleIntent.Detail(personId)
   ↓
PeopleViewModel       PeopleEffect.NavigateTo(personId)
   ↓
PeopleAdapter         EffectHandler → onNavigateTo(personId)
   ↓
AppNavigation         navigator.navigateTo(from = PeopleKey, PersonKey(personId))
   ↓
SingleNavigator       Guard: PeopleKey aktiv? → add()
   ↓
SingleNavDisplay      Backstack geändert → Rekomposition, transitionSpec
```

**Text:**
- Event → Intent → Effect: wie in 3.4 EffectHandling
- Navigation ist ein Effect: ViewModel sagt *wohin*, nicht *wie*
- Neu: AppNavigation ruft den Navigator, nicht mehr den Backstack direkt
- Ergebnis: Backstack [PeopleKey, PersonKey(id)]

**Kernaussage:** Das ViewModel kennt weder Backstack noch Navigator. Es meldet nur den Wunsch als Effect.

---

## Folie 19 – Programmlauf Back

**Titel:** 3.5 Navigation – Shared: Programmlauf PersonScreen → PeopleScreen
**Label:** A3_03_Navigation

**Speichern / Abbrechen (fachliches Back):**
```
PersonViewModel   PersonEffect.NavigateBack(BackReason.Save | Cancel)
   ↓
PersonAdapter     onNavigateBack(reason)
   ↓
AppNavigation     navigator.navigateBack(from = PersonKey, reason.toPopReason())
   ↓
SingleNavigator   Guard → popReason setzen → remove()
   ↓
SingleNavDisplay  popTransitionSpec(SAVE | CANCEL)
```

**System Back / Predictive Back:**
```
NavDisplay.onBack → navigator.onSystemBack()
   → navigateBack(oberster Key, CANCEL)
   → false am Root → activity.finish()
```

**Text:**
- Save: erst speichern, dann Effect NavigateBack(Save) → Save-Animation
- Cancel / System Back: Cancel-Animation
- PersonKey wird entfernt → ViewModelStore des Entries → PersonViewModel freigegeben
- Am Root: Navigator lehnt ab → App wird beendet

**Kernaussage:** Fachliches Back und System Back enden beide im Navigator. Nur der PopReason unterscheidet die Animation.

---

## Folie 20 – Zusammenfassung

**Titel:** 3.5 Navigation – Shared: Merksätze

**Text:**
- Navigationstechnik einmal in Shared, Navigationsziele in der App
- **State** hält – **Navigator** ändert – **Display** zeigt
- Backstack von außen nur lesbar → Änderungen nur über den Navigator
- Jeder Navigationswunsch nennt seinen Absender (from) → nur der aktive Visit navigiert
- entryId macht jeden Besuch eindeutig
- Feature-Typen (BackReason) → Shared-Typen (PopReason) in AppNavigation
- ViewModel meldet Navigation als Effect, kennt keinen Navigator
- Später: dieselbe Navigation in A5_01 (Room) und A5_10 (Retrofit) → unabhängig von der Datenquelle

**Ausblick:** Bottom Navigation mit mehreren Backstacks: gleiches Prinzip mit MultiNavigationState, MultiNavigator, MultiNavDisplay.
