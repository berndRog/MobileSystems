# Shared Navigation – vollständige aktuelle Quellcodebeispiele

Vollständige Kopien der verlinkten Produktions- und Testdateien. Die Shared-Beispiele enthalten den Kommentarstand AP 8b.2 auf Basis `31869ef3`. Die Versionsangaben der Anwendungsbeispiele beziehen sich auf ihren jeweiligen Quellenstand. Die technische Navigationsabnahme steht im [Prüfbericht AP 7b.4](SharedNavigationValidation7b4.md).

## BackStackOperations.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `167886f89e1f819aeb7d5f3b649eb4635e74ae0b933eaf7376e0cfaf1c69b5c9`.
Lernziel: Interne Push-/Pop-Helfer, Root-Schutz und Logging ohne Fachlogik.

```kotlin
package de.rogallab.mobile.shared.ui.navigation

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.domain.utilities.Alog

private const val TAG = "<-AppNavigation"

// Der angehängte NavKey wird zum aktuellen Ziel.
// Dessen UI liefert der EntryProvider.
internal fun add(
   destination: NavKey,
   backStack: MutableList<NavKey>,
) {
   // Der Backstack enthält nur NavKeys. UI und fachliche Daten
   // bleiben außerhalb der Liste.
   backStack.add(destination)

   logNavigationOperation("add", destination, backStack)
}

// Entfernt das aktuelle Ziel, sofern es über dem Root Entry liegt.
internal fun remove(
   backStack: MutableList<NavKey>,
) {
   if (backStack.size > 1) {
      // Der Root Entry muss beim Zurücknavigieren erhalten bleiben.
      val removedDestination = backStack.removeLastOrNull()
      logNavigationOperation("pop", removedDestination, backStack)
   } else {
      logNavigationOperation(
         "pop ignored - root remains",
         backStack.lastOrNull(),
         backStack,
      )
   }
}

// Protokolliert die Operation und den gesamten aktuellen Backstack.
internal fun logNavigationOperation(
   operation: String,
   destination: NavKey?,
   backStack: List<NavKey>,
) {
   val destinationText = destination?.toString() ?: "none"
   val stackText = backStack.joinToString(
      separator = " -> ",
      prefix = "[",
      postfix = "]",
   )

   Alog.d(
      TAG,
      "$operation: $destinationText | stack(${backStack.size}) = $stackText",
   )
}

/*
 * Didaktik und Lernziele
 *
 * Navigation 3 verwendet eine veränderbare Liste von NavKeys als Backstack.
 * Diese Funktionen kapseln Hinzufügen, Entfernen und Protokollieren.
 * Fachliches Save oder Cancel muss vor dem angeforderten Pop verarbeitet sein;
 * die Backstack-Funktionen führen keine Persistenz oder Bildbereinigung aus.
 */
```

## NavigationAnimations.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `34febe7692fd8fd12ae3716e6140e65dca40a039f2061fe3316ed3cf60fda108`.
Lernziel: Vorwärts-, Save-/Cancel- und Predictive-Transitionen aus expliziter Dauer erzeugen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Liefert die Übergänge für Navigation 3 mit einer gemeinsamen Dauer in
 * Millisekunden. Die Auswahl zwischen Save und Cancel erfolgt über [PopReason].
 */
class NavigationAnimations(private val animationDuration: Int) {

   // Vorwärtsnavigation:
   // - Der neue Screen schiebt sich von rechts ins Bild.
   // - Der bisherige Screen weicht nach links aus.
   val enterTransitionSpec: AnimatedContentTransitionScope<*>.() -> ContentTransform = {
      Alog.d("<-enterTransitionSpec", "slideHorizontally")
      slideInHorizontally(
         initialOffsetX = { fullWidth -> fullWidth },
         animationSpec = tween(animationDuration),
      ) togetherWith slideOutHorizontally(
         targetOffsetX = { fullWidth -> -fullWidth },
         animationSpec = tween(animationDuration),
      )
   }

   // Beim Pop unterscheiden sich die Animationen für Save und Cancel.
   /**
    * Liefert die Rückwärtsanimation für den beim Pop gesetzten [PopReason].
    */
   fun popTransitionSpec(
      popReason: PopReason,
   ): AnimatedContentTransitionScope<*>.() -> ContentTransform = {
      when (popReason) {
         PopReason.SAVE -> {
            Alog.d("<-popTransitionSpec", "slideHorizontally popReason=$popReason")
            slideInHorizontally(
               initialOffsetX = { fullWidth -> -fullWidth },
               animationSpec = tween(animationDuration),
            ) togetherWith slideOutHorizontally(
               targetOffsetX = { fullWidth -> fullWidth },
               animationSpec = tween(animationDuration),
            )
         }

         PopReason.CANCEL -> {
            Alog.d("<-popTransitionSpec", "fadeIn+slideOutVertically popReason=$popReason")
            fadeIn(
               animationSpec = tween(animationDuration),
            ) togetherWith (
               slideOutVertically(
                  targetOffsetY = { fullHeight -> fullHeight },
                  animationSpec = tween(animationDuration),
               ) + fadeOut(
                  animationSpec = tween(animationDuration),
               )
            )
         }
      }
   }

   // Predictive Back macht die Geste durch Skalieren und Überblenden sichtbar.
   val predictivePopTransitionSpec: AnimatedContentTransitionScope<*>.(Int) -> ContentTransform = { _ ->
      Alog.d("<-predictivePopTransitionSpec", "scale+fade")
      (
         scaleIn(
            initialScale = 0.5f,
            animationSpec = tween(animationDuration),
         ) + fadeIn(
            animationSpec = tween(animationDuration),
         )
      ) togetherWith (
         scaleOut(
            targetScale = 0.5f,
            animationSpec = tween(animationDuration),
         ) + fadeOut(
            animationSpec = tween(animationDuration),
         )
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Bewegungsrichtung hilft, Push und Pop auch ohne Änderung
 *    der Toolbar zu erkennen.
 * - SAVE verwendet eine horizontale Rückbewegung. CANCEL blendet den vorherigen
 *   Screen ein und bewegt den aktuellen Screen nach unten.
 * - Predictive Back nutzt Skalieren und Überblenden für die Vorschau.
 *
 * Lernziel: transitionSpec, popTransitionSpec
 * und predictivePopTransitionSpec zuordnen.
 */
```

## PopReason.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `c495fe816b2cc331f49b0ec5024077e3ee35c478e56d95ecd7c70374792f9a2e`.
Lernziel: Den Darstellungsgrund von der fachlichen Operation unterscheiden.

```kotlin
package de.rogallab.mobile.shared.ui.navigation

/**
 * Wählt die Übergangsvariante für einen Pop.
 * [SAVE] steht für die von der Anwendung gemeldete Rückkehr nach dem Speichern.
 * [CANCEL] wird auch für System Back verwendet.
 */
enum class PopReason {
   SAVE,
   CANCEL,
}

/*
 * Didaktik und Lernziele
 *
 * Fachliches Speichern und Verwerfen sind Aufgaben des Features. Der PopReason
 * übermittelt dem NavDisplay die passende Rückwärtsanimation.
 */
```

## single/SingleNavigationState.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `d7bc37a366fe7a820d75e80867daed41800afd8bdb8eaeca0a61c5d124451c8c`.
Lernziel: Lesende reaktive Stack-Ansicht und expliziter StartKey.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import de.rogallab.mobile.shared.ui.navigation.PopReason
import java.util.Collections

/**
 * Hält einen Backstack und den PopReason für die Single-Backstack-Navigation.
 * Die öffentliche [backStack]-Ansicht bleibt reaktiv und ist schreibgeschützt.
 */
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

   /**
    * Prüft, ob [key] dem aktuellen obersten NavKey entspricht.
    * Ein wertgleicher, wiederhergestellter Key bezeichnet denselben Visit.
    */
   fun isActive(key: NavKey): Boolean =
      backStack.lastOrNull() == key
}

/**
 * Erzeugt den Zustand für einen speicherbaren Backstack.
 * @param startKey Root Entry, wenn kein Backstack aus Saveable State
 *    wiederhergestellt wird.
 */
@Composable
fun rememberSingleNavigationState(
   startKey: NavKey,
): SingleNavigationState {
   val backStack = rememberNavBackStack(startKey)

   return remember(backStack) {
      SingleNavigationState(mutableBackStack = backStack)
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der State hält den Backstack. Der SingleNavigator entscheidet, wann er
 * ihn ändert. Die Factory stellt den gespeicherten Backstack wieder her.
 * PopReason beginnt im neu erzeugten Zustand mit CANCEL.
 */
```

## single/SingleNavigator.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `0d68334a3daff830adc1387b71213a00f6f5f7e74a40966db1b8938d89ef90b0`.
Lernziel: Aktive Visit-Guards, Root-Schutz und unveränderter Root-PopReason.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.add
import de.rogallab.mobile.shared.ui.navigation.remove
import de.rogallab.mobile.shared.ui.navigation.logNavigationOperation

/**
 * Ändert den Backstack der Single-Backstack-Navigation. Die Anwendung
 * verarbeitet fachliche Aktionen selbst und übergibt den auslösenden NavKey.
 */
class SingleNavigator(
   private val navigationState: SingleNavigationState,
) {
   /**
    * Hängt [destination] an, wenn [from] dem obersten Key entspricht.
    * @return `true`, wenn der Backstack erweitert wurde.
    */
   fun navigateTo(
      from: NavKey,
      destination: NavKey,
   ): Boolean {
      // Callbacks verdeckter, entfernter oder abgelöster
      // Visits werden abgelehnt.
      if (!navigationState.isActive(from)) return false

      add(
         destination = destination,
         backStack = navigationState.mutableBackStack,
      )
      return true
   }

   /**
    * Entfernt den obersten Entry und setzt [reason], wenn [from] aktiv ist und
    * ein Vorgänger im Backstack liegt.
    * @return `true` bei einem Pop. Bei `false` bleiben Backstack
    *    und PopReason erhalten.
    */
   fun navigateBack(
      from: NavKey,
      reason: PopReason = PopReason.CANCEL,
   ): Boolean {
      val stack = navigationState.mutableBackStack

      // Nur der aktive Visit darf sich schließen.
      // Der Root Entry bleibt erhalten.
      if (!navigationState.isActive(from) || stack.size <= 1) {
         return false
      }

      // Erst ein akzeptierter Pop übernimmt den neuen PopReason.
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   /**
    * Entfernt den obersten Entry mit CANCEL. Am Root Entry liefert die Funktion
    * `false` und lässt den PopReason unverändert.
    */
   fun onSystemBack(): Boolean {
      val from = navigationState.backStack.lastOrNull() ?: return false

      // Am Root Entry liefert navigateBack false und lässt
      // den Zustand unverändert.
      return navigateBack(
         from = from,
         reason = PopReason.CANCEL,
      )
   }

   fun logStack(operation: String) {
      logNavigationOperation(
         operation = operation,
         destination = navigationState.backStack.lastOrNull(),
         backStack = navigationState.backStack,
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Navigator vergleicht den NavKey des Callbacks mit dem obersten Key. Damit
 * bleibt ein verspäteter Callback eines früheren Visits auch dann wirkungslos,
 * wenn inzwischen dieselbe fachliche Entität erneut geöffnet wurde.
 */
```

## single/SingleNavDisplay.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `8c17488f03c89dadcf5bdd68ce9696a7e73be4e415d8ea6820c39bf14d85228a`.
Lernziel: Permanente Decorators, explizite Dauer und vorhandener Back-Callback.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.shared.ui.navigation.NavigationAnimations

/**
 * Zeigt einen Backstack mit Decorators für Saveable State und ViewModelStore.
 * @param onSystemBack Verarbeitet System Back. Bei `false` versucht
 *    das Display, die aktuelle Activity zu beenden.
 */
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

   // Beide Decorators bleiben bei jedem Entry-Wechsel an derselben
   // Stelle der Composition.
   NavDisplay(
      backStack = navState.backStack,
      modifier = modifier,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = entryProvider,
      onBack = {
         if (!onSystemBack()) activity?.finish()
      },
      transitionSpec = animations.enterTransitionSpec,
      popTransitionSpec = animations.popTransitionSpec(navState.popReason),
      predictivePopTransitionSpec = animations.predictivePopTransitionSpec,
   )
}

/*
 * Didaktik und Lernziele
 *
 * Ein Decorator ergänzt den Entry um die für seine Lebensdauer benötigte
 * Infrastruktur. Der SingleNavigator verarbeitet die Back-Operation.
 * An der Root-Szene kann Androids reguläre Activity-Back-Verarbeitung greifen,
 * da NavDisplay eine Vorgängerszene benötigt.
 */
```

## multiple/MultiNavigationState.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `3ca4a6d4686efa98753318a1e0a5ebdc2f7b827afe3e4bf86835d2b4c11546c0`.
Lernziel: Statische TopLevel-Konfiguration, getrennte Historien und reaktive Owner-Abfragen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import de.rogallab.mobile.shared.ui.navigation.PopReason
import java.util.Collections

/**
 * Hält die Tab-Auswahl und einen eigenen Backstack je konfigurierter
 * Top-Level-Destination. Die öffentlichen Stack-Ansichten sind schreibgeschützt
 * und spiegeln Änderungen am jeweiligen Backstack.
 */
@Stable
class MultiNavigationState internal constructor(
   topLevelKeys: List<TopLevelKey>,
   internal val backStacks: Map<TopLevelKey, MutableList<NavKey>>,
   internal val selectedTopLevelState: MutableState<TopLevelKey>,
) {
   val topLevelKeys: List<TopLevelKey> =
      Collections.unmodifiableList(topLevelKeys.toList())

   private val stackViews: Map<TopLevelKey, List<NavKey>> =
      backStacks.mapValues { (_, stack) -> Collections.unmodifiableList(stack) }

   val selectedTopLevel: TopLevelKey
      get() = selectedTopLevelState.value

   val startTopLevel: TopLevelKey
      get() = topLevelKeys.first()

   val backStack: List<NavKey>
      get() = stackFor(selectedTopLevel)

   var popReason by mutableStateOf(PopReason.CANCEL)
      internal set

   /**
    * Liefert die reaktive, schreibgeschützte Ansicht
    * für einen konfigurierten Key.
    * @throws NoSuchElementException Falls der Key zu keinem
    *    konfigurierten Backstack gehört.
    */
   fun stackFor(key: TopLevelKey): List<NavKey> = stackViews.getValue(key)

   /**
    * Liefert `true`, wenn [owner] ausgewählt ist und [key] dem obersten
    * NavKey entspricht. Die Wertgleichheit des Keys entscheidet.
    * Andere Visits derselben Entität können andere Keys haben.
    */
   fun isActive(
      owner: TopLevelKey,
      key: NavKey,
   ): Boolean =
      selectedTopLevel == owner && stackFor(owner).lastOrNull() == key
}

/**
 * Erzeugt einen stabilen Navigationszustand mit Saveable State für die Auswahl
 * und für jeden Backstack.
 * @param topLevelKeys Geordnete, statische Konfiguration.
 *    Der erste Key ist die Startdestination.
 * @throws IllegalArgumentException Bei leerer Liste, doppelten Keys
 *    oder geänderter Konfiguration.
 */
@Composable
fun rememberMultiNavigationState(
   topLevelKeys: List<TopLevelKey>,
): MultiNavigationState {
   require(topLevelKeys.isNotEmpty()) { "Configure at least one top-level destination." }
   require(topLevelKeys.distinct().size == topLevelKeys.size) { "Top-level keys must be distinct." }
   val configuredKeys = remember { topLevelKeys.toList() }
   require(configuredKeys == topLevelKeys) { "Top-level configuration must remain static." }

   // Eine feste Aufrufreihenfolge ordnet jeder Destination ihren
   // gespeicherten Backstack zu.
   val backStacks: Map<TopLevelKey, NavBackStack<NavKey>> =
      configuredKeys.associateWith { rememberNavBackStack(it) }
   val selectedTopLevel = rememberNavKey(
      initialKey = configuredKeys.first(),
      topLevelKeys = configuredKeys,
   )
   return remember {
      MultiNavigationState(
         topLevelKeys = configuredKeys,
         backStacks = backStacks,
         selectedTopLevelState = selectedTopLevel,
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * Top-Level-Auswahl und Historien sind voneinander unabhängig.
 * rememberNavBackStack speichert jede Historie, rememberNavKey die Auswahl.
 * PopReason beginnt nach einer Wiederherstellung erneut mit CANCEL,
 * da ihn die Factory nicht speichert.
 */
```

## multiple/MultiNavigator.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `7e1e44586f0cde7f427a4a5bc62d2fa1ca3b72dfc716ffd9257aad6d3a41c1b9`.
Lernziel: Owner-/Visit-Guards, Tab-Erhaltung und System Back zum Start-Stack.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.add
import de.rogallab.mobile.shared.ui.navigation.remove
import de.rogallab.mobile.shared.ui.navigation.logNavigationOperation

/**
 * Ändert die Tab-Auswahl oder den Backstack der aktiven Destination.
 * Die Anwendung übergibt die fachlichen Ziele und führt
 * Speicher- oder Abbruchaktionen selbst aus.
 */
class MultiNavigator(
   private val navigationState: MultiNavigationState,
) {
   /**
    * Wählt einen konfigurierten Tab. Auch die erneute Auswahl desselben Keys
    * erhält alle Backstacks und den PopReason.
    */
   fun selectTab(key: TopLevelKey) {
      // Beim Tabwechsel und bei erneuter Auswahl bleiben
      // alle Backstacks erhalten.
      navigationState.selectedTopLevelState.value = key
      logNavigationOperation("select tab", key, navigationState.backStack)
   }

   /**
    * Hängt [destination] an den Backstack des konfigurierten [owner] an.
    * @param from Key des auslösenden Visits.
    * @return `true` bei einem Push, `false` bei inaktivem Owner
    *    oder abweichendem obersten Key.
    */
   fun navigateTo(
      owner: TopLevelKey,
      from: NavKey,
      destination: NavKey,
   ): Boolean {
      // Callbacks verdeckter Entries, inaktiver Owner oder früherer
      // Visits werden abgelehnt.
      if (!navigationState.isActive(owner = owner, key = from)) return false
      add(
         destination = destination,
         backStack = navigationState.backStacks.getValue(owner),
      )
      return true
   }

   /**
    * Entfernt den obersten Entry des konfigurierten [owner],
    * wenn [from] aktiv ist und über dem Root Entry liegt.
    * Bei einem akzeptierten Pop übernimmt der Zustand [reason].
    * @return `true`, wenn der Entry entfernt wurde.
    */
   fun navigateBack(
      owner: TopLevelKey,
      from: NavKey,
      reason: PopReason = PopReason.CANCEL,
   ): Boolean {
      val stack = navigationState.backStacks.getValue(owner)

      // Nur der aktive Visit darf sich schließen.
      // Sein Root Entry bleibt erhalten.
      if (!navigationState.isActive(owner = owner, key = from) || stack.size <= 1) return false

      // Erst ein akzeptierter Pop übernimmt den neuen PopReason.
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   /**
    * Setzt den PopReason auf CANCEL. Entfernt zuerst einen Detail-Entry
    * im ausgewählten Backstack. An dessen Root Entry wechselt der Navigator
    * gegebenenfalls zum Start-Tab.
    * @return `false` am Root Entry des Start-Tabs, sonst `true`.
    */
   fun onSystemBack(): Boolean {
      // System Back setzt CANCEL auch am Root Entry des Start-Tabs.
      navigationState.popReason = PopReason.CANCEL

      // Solange der ausgewählte Backstack einen Detail-Entry hat,
      // wird dieser entfernt.
      if (navigationState.backStack.size > 1) {
         remove(navigationState.backStacks.getValue(navigationState.selectedTopLevel))
         return true
      }

      // Vom Root Entry eines anderen Tabs geht es zum Start-Tab.
      // Alle Backstacks bleiben erhalten.
      if (navigationState.selectedTopLevel != navigationState.startTopLevel) {
         val from = navigationState.selectedTopLevel
         navigationState.selectedTopLevelState.value = navigationState.startTopLevel
         logNavigationOperation(
            "back to start from $from",
            navigationState.backStack.lastOrNull(),
            navigationState.backStack,
         )
         return true
      }

      // Am Root Entry des Start-Tabs entscheidet der Aufrufer
      // über das Ende der Activity.
      return false
   }

   fun logStacks(operation: String) {
      navigationState.backStacks.forEach { (key, stack) ->
         logNavigationOperation("$operation $key", stack.lastOrNull(), stack)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Owner-Prüfung bindet fachbereichsübergreifende Ziele an ihre Herkunft.
 * Beim Wechsel zu einer Fahrzeugdestination kann der Personen-Backstack
 * daher zuständig bleiben. Der Guard prüft den auslösenden Visit
 * erst bei Ausführung des Callbacks. So können verspätete Effects
 * den aktuellen Visit nicht beenden.
 */
```

## multiple/MultiNavDisplay.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `f706db083727579db21ec84907485935189d36c92f3721e11fb76c7a0f4aa0c9`.
Lernziel: Dekorierte Entries und Transitionen ohne AppTiming-/Koin-Abhängigkeit.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.shared.ui.navigation.NavigationAnimations

/**
 * Zeigt die dekorierten Entries der Multiple-Backstack-Navigation an.
 * @param entryProviderFor Liefert pro Owner den EntryProvider,
 *    auch für inaktive Backstacks.
 * @param onSystemBack Verarbeitet System Back. Bei `false` versucht
 *    das Display, die aktuelle Activity zu beenden.
 */
@Composable
fun MultiNavDisplay(
   navState: MultiNavigationState,
   onSystemBack: () -> Boolean,
   animationDuration: Int,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProviderFor: (owner: TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
) {
   val navigationAnimations = remember(animationDuration) {
      NavigationAnimations(animationDuration)
   }
   val activity = LocalActivity.current
   val entries = navState.toDecoratedEntries(entryProviderFor)

   NavDisplay(
      modifier = modifier,
      entries = entries,
      onBack = { if (!onSystemBack()) activity?.finish() },
      transitionSpec = navigationAnimations.enterTransitionSpec,
      popTransitionSpec = navigationAnimations.popTransitionSpec(navState.popReason),
      predictivePopTransitionSpec = navigationAnimations.predictivePopTransitionSpec,
   )
}

/*
 * Didaktik und Lernziele
 *
 * MultiNavDisplay verbindet die dekorierten Entries mit den Übergängen
 * von Navigation 3. Die Auswahl und die Backstacks bleiben auch während
 * der Vorschau einer Predictive-Back-Geste im Navigationszustand.
 * Erst der Back-Callback verarbeitet die abgeschlossene Geste.
 */
```

## multiple/NavigationEntries.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `081caad18c67bfe5f127ff10101d91785f81b255f19dbb1fc895d6cffcecb912`.
Lernziel: Jede Historie unabhängig dekorieren und das Start-Präfix zusammensetzen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/**
 * Erzeugt dekorierte Entries für alle konfigurierten Backstacks. Jeder
 * Backstack erhält eigene Decorators für Saveable State und ViewModelStore.
 * @param entryProviderFor Liefert den EntryProvider für den jeweiligen Owner.
 * @return Entries des Start-Backstacks, bei abweichender Auswahl gefolgt
 *    von den Entries des ausgewählten Backstacks.
 */
@Composable
fun MultiNavigationState.toDecoratedEntries(
   entryProviderFor: (TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
   // Die feste Reihenfolge der Owner hält die Positionen der Decorators
   // in der Composition stabil.
   val entriesByTab = this.topLevelKeys.associateWith { owner ->
      rememberDecoratedNavEntries(
         backStack = stackFor(owner),
         entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberViewModelStoreNavEntryDecorator<NavKey>(),
         ),
         entryProvider = entryProviderFor(owner),
      )
   }

   // Der vollständige Start-Backstack liegt unter dem ausgewählten Backstack.
   // So findet Predictive Back am Root Entry eines anderen
   // Tabs die vorherige Szene.
   val start = startTopLevel
   val selected = selectedTopLevel
   return if (selected == start) entriesByTab.getValue(start)
   else entriesByTab.getValue(start) + entriesByTab.getValue(selected)
}

/*
 * Didaktik und Lernziele
 *
 * Saveable State und ViewModelStore haben verschiedene Aufgaben. Gespeicherte
 * Werte können nach State Restoration einen neuen Entry initialisieren.
 * Der Store hält die ViewModel-Instanz des laufenden Visits auch
 * bei einem Tabwechsel. Ein Pop kann den Store freigeben. Ein neuer Visit
 * hat einen eigenen Store.
 */
```

## multiple/RememberNavKey.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `d88cd15ee315b0df1e4125d3012a6d9a0ebe14d84859afe82cc59f08b5caae38`.
Lernziel: Typisierte Auswahl durch NavKeySerializer über Modulgrenzen speichern.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Speichert die Top-Level-Auswahl als konkreten serialisierbaren NavKey. Die
 * Wiederherstellung fällt bei einem lesbaren, unzulässigen Key auf den ersten
 * konfigurierten Key zurück. Fehler beim Deserialisieren werden weitergegeben.
 * @param initialKey Konfigurierter Key für den ersten Zustand
 *    ohne gespeicherte Auswahl.
 * @param topLevelKeys Nicht leere Liste verschiedener Keys. Der Aufrufer
 *    schreibt nur konfigurierte Keys in den zurückgegebenen Zustand.
 */
@Composable
fun rememberNavKey(
   initialKey: TopLevelKey,
   topLevelKeys: List<TopLevelKey>,
): MutableState<TopLevelKey> {
   require(topLevelKeys.isNotEmpty()) { "Configure at least one top-level destination." }
   require(topLevelKeys.distinct().size == topLevelKeys.size) { "Top-level keys must be distinct." }
   require(initialKey in topLevelKeys) { "The initial key must be configured." }
   val serializer = remember(topLevelKeys) {
      TopLevelKeyStateSerializer(topLevelKeys.toList())
   }
   return rememberSerializable(stateSerializer = serializer) {
      mutableStateOf(initialKey)
   }
}

// Für das Speicherformat ist der vorhandene Android-Serializer
// von Navigation 3 zuständig.
internal class TopLevelKeyStateSerializer(
   private val topLevelKeys: List<TopLevelKey>,
) : KSerializer<TopLevelKey> {
   private val navKeySerializer = NavKeySerializer<NavKey>()
   override val descriptor: SerialDescriptor = navKeySerializer.descriptor

   override fun serialize(
      encoder: Encoder,
      value: TopLevelKey,
   ) {
      navKeySerializer.serialize(encoder, value)
   }

   override fun deserialize(decoder: Decoder): TopLevelKey {
      val restored = navKeySerializer.deserialize(decoder)
      // Der gespeicherte Wert kann z. B. aus einer früheren
      // Tab-Konfiguration stammen.
      return if (restored is TopLevelKey && restored in topLevelKeys) restored
      else topLevelKeys.first()
   }
}

/*
 * Didaktik und Lernziele
 *
 * Gespeichert wird ein konkreter Key, niemals dessen Listenindex.
 * NavKeySerializer verwendet unter Android den konkreten Klassennamen und
 * dessen generierten Serializer, auch wenn die Klasse im App-Modul liegt.
 * Shared implementiert keine eigene Reflection und keine Serializer-Registry.
 * Die offene TopLevelKey-Schnittstelle wird nicht durch ihren eigenen
 * polymorphen Standardserializer gespeichert; die explizite Delegation bleibt.
 * Ein lesbarer, aber hier unzulässiger Key fällt auf die erste Wurzel zurück.
 * Beschädigte Daten oder fehlende Key-Klassen werfen weiterhin ihren Fehler.
 * Anwendungstests prüfen die Restoration mit konkreten Keys über Modulgrenzen.
 */
```

## multiple/TopLevelKey.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKey.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `ae3d8991fdba51c8928f41aa0ff2ce59afa7c7a0ea0d16621d4571f2f6e7c150`.
Lernziel: Einen offenen technischen Vertrag von konkreten App-Keys trennen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey

/**
 * Markiert den Root Entry eines Backstacks und liefert Icon und Beschriftung
 * für die BottomNavigation. Die Anwendung definiert und serialisiert
 * ihre konkreten Keys.
 */
interface TopLevelKey : NavKey {
   val icon: ImageVector
   @get:StringRes val labelRes: Int
}

/*
 * Didaktik und Lernziele
 *
 * Shared arbeitet gegen TopLevelKey. Konkrete Keys und Ressourcen bleiben im
 * Anwendungsmodul. Das Interface bündelt dadurch die nötigen Angaben für
 * Navigation und Tab-Darstellung, ohne konkrete Ziele in Shared festzulegen.
 */
```

## multiple/AppBottomNavigation.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `8d9d66f6521eac10a8610efdb27c5beaa2f9c70b3f5c3ab8cecb4c94269b37e6`.
Lernziel: Konfigurierte Reihenfolge und Auswahl zustandslos darstellen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource

/**
 * Zeigt die konfigurierten Tabs in der übergebenen Reihenfolge an.
 * Die Auswahl stammt aus [selectedTopLevel]. Jeder Klick meldet den zugehörigen
 * Key an [onTopLevelSelected], auch bei erneuter Auswahl des aktiven Tabs.
 */
@Composable
fun AppBottomNavigation(
   topLevelKeys: List<TopLevelKey>,
   selectedTopLevel: TopLevelKey,
   onTopLevelSelected: (TopLevelKey) -> Unit,
) {
   NavigationBar(modifier = Modifier.testTag("bottomNavigationBar")) {
      topLevelKeys.forEach { key ->
         val selected = key == selectedTopLevel
         val label = stringResource(key.labelRes)
         NavigationBarItem(
            selected = selected,
            onClick = { onTopLevelSelected(key) },
            icon = {
               Icon(
                  imageVector = key.icon,
                  contentDescription = label,
               )
            },
            label = { Text(label) },
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Anwendung hält die Auswahl und reagiert auf Klicks.
 * Damit lässt sich das Composable mit vorgegebenen Keys und einem Callback
 * getrennt von der Navigation testen.
 */
```

## AppNavigation: A5_01_PeopleRoom3

A4_01 übernimmt in AP 10.2 diese AppNavigation bytegleich. Für A4_01 gilt derselbe SHA-256-Wert wie für die unten gezeigte A5_01-Datei. Die lokalen NavigationKeys sind ebenfalls bytegleich. SHA-256 der Keys `e21913447a9a22ac975948a6ebf4f89d3d43bd3062b77f52e61f82889471163c`. [A4_01-AppNavigation](../../A4_01_ImagePicker/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt) · [A4_01-NavigationKeys](../../A4_01_ImagePicker/src/main/java/de/rogallab/mobile/ui/navigation/NavigationKeys.kt)

Projekt: A5_01_PeopleRoom3
Pfad: [A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `f0d137b158937abf3a7b9fa07b4b9cb14c2cd3a95ad99597d65281881653e48e`.
Lernziel: Keys, EntryProvider, Koin-ViewModels, Snackbar und fachliche Callbacks lokal mit Shared verbinden.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }

   // Das Listen-ViewModel liegt oberhalb der Entries und überdauert
   // einzelne Editor-Visits.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Liste
   // und Editor erhalten.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   val provider = entryProvider<NavKey> {
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onConfirmRemove = { message, actionLabel, personId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     peopleViewModel.onIntent(
                        PeopleIntent.ConfirmRemove(personId),
                     )
                  },
               )
            },
            onNavigateTo = { personId ->
               navigator.navigateTo(
                  from = key,
                  destination = PersonKey(personId = personId),
               )
            },
         )
      }

      entry<PersonKey> { key ->
         // Jeder Editor-Visit erhält sein ViewModel aus dem
         // ViewModelStore seines Entry.
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }

         PersonAdapter(
            viewModel = personViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onNavigateBack = { reason ->
               // Das Feature hat die Eingaben geprüft, gespeichert
               // und die Editor-Session abgeschlossen.
               navigator.navigateBack(
                  from = key,
                  reason = reason.toPopReason(),
               )
            },
         )
      }
   }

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

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verbindet Keys, ViewModels, Adapter und Host-Callbacks.
 * SingleNavigationState besitzt Zustand, SingleNavigator Operationen
 * und Guards. Das Listen-ViewModel lebt oberhalb der Ziele; der Editor gehört
 * seinem Entry. Snackbar-State und Controller-Scope überleben Zielwechsel.
 * Nur der aktive Besuch komponiert einen Host; dessen Timeout startet beim
 * Hostwechsel neu. Eine Löschbestätigung behält Listen-ViewModel und Person-ID.
 * Erst ihre Action sendet ConfirmRemove; Ablauf und Dismiss verändern
 * keine Daten. Der SingleNavigator kennt weder Repositories noch fachliche
 * Bildsession-Regeln. Toolbar-Save, System-Back-Cancel und Closing-Guards
 * bleiben beim Feature.
 */
```

## AppNavigation: A5_02_UsedCarsRoom3

Projekt: A5_02_UsedCarsRoom3
Pfad: [A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `86227f1730dbea87ad91dd59bad8483478d2b80bf17e3e924472f8db8c7add03`.
Lernziel: Keys, EntryProvider, Koin-ViewModels, Snackbar und fachliche Callbacks lokal mit Shared verbinden.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.input_detail.comp.CarAdapter
import de.rogallab.mobile.ui.cars.list.CarsIntent
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.cars.list.comp.CarsAdapter
import de.rogallab.mobile.ui.navigation.CarKey
import de.rogallab.mobile.ui.navigation.CarsKey
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.navigation.TDriveKey
import de.rogallab.mobile.ui.navigation.TDrivesKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.tdrives.input_detail.TDriveViewModel
import de.rogallab.mobile.ui.tdrives.input_detail.comp.TDriveAdapter
import de.rogallab.mobile.ui.tdrives.list.TDrivesIntent
import de.rogallab.mobile.ui.tdrives.list.TDrivesViewModel
import de.rogallab.mobile.ui.tdrives.list.comp.TDrivesAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   // Der Host hält Navigationszustand und Navigator oberhalb
   // der einzelnen Entries.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Die Listen-ViewModels bleiben bei Editor-Visits und Tabwechseln erhalten.
   val peopleViewModel = koinViewModel<PeopleViewModel>()
   val carsViewModel = koinViewModel<CarsViewModel>()
   val tDrivesViewModel = koinViewModel<TDrivesViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Liste
   // und Editor erhalten.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Der EntryProvider bindet jeden Entry an den Owner seines Backstacks.
   MultiNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
   ) { owner ->
      entryProvider {
         entry<PeopleKey> { key ->
            PeopleAdapter(
               viewModel = peopleViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onConfirmRemove = { message, actionLabel, personId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { peopleViewModel.onIntent(PeopleIntent.ConfirmRemove(personId)) },
                  )
               },
               onNavigateTo = { personId ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = PersonKey(personId = personId),
                  )
               },
            )
         }

         entry<PersonKey> { key ->
            // Der Decorator stellt den ViewModelStore dieses Visits bereit.
            val viewModel = koinViewModel<PersonViewModel> { parametersOf(key.personId) }
            PersonAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Das Feature hat Save oder Cancel und seine
                  // Busy- und Closing-Guards verarbeitet.
                  navigator.navigateBack(
                     owner = owner,
                     from = key,
                     reason = reason.toPopReason(),
                  )
               },
               onNavigateToCar = { carId ->
                  // Das vom Personenformular geöffnete Fahrzeug bleibt
                  // im Backstack desselben Owners.
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = CarKey(carId = carId),
                  )
               },
            )
         }

         entry<CarsKey> { key ->
            CarsAdapter(
               viewModel = carsViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onConfirmRemove = { message, actionLabel, carId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { carsViewModel.onIntent(CarsIntent.ConfirmRemove(carId)) },
                  )
               },
               onNavigateTo = { carId ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = CarKey(carId = carId),
                  )
               },
            )
         }

         entry<CarKey> { key ->
            // Der Decorator stellt den ViewModelStore dieses Visits bereit.
            val viewModel = koinViewModel<CarViewModel> { parametersOf(key.carId) }
            CarAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Das Feature hat Save oder Cancel und seine
                  // Busy- und Closing-Guards verarbeitet.
                  navigator.navigateBack(
                     owner = owner,
                     from = key,
                     reason = reason.toPopReason(),
                  )
               },
            )
         }

         entry<TDrivesKey> { key ->
            TDrivesAdapter(
               viewModel = tDrivesViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onConfirmRemove = { message, actionLabel, tDriveId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { tDrivesViewModel.onIntent(TDrivesIntent.ConfirmRemove(tDriveId)) },
                  )
               },
               onNavigateTo = { tDriveId ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = TDriveKey(tDriveId = tDriveId),
                  )
               },
            )
         }

         entry<TDriveKey> { key ->
            // Der Decorator stellt den ViewModelStore dieses Visits bereit.
            val viewModel = koinViewModel<TDriveViewModel> { parametersOf(key.tDriveId) }
            TDriveAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Das Feature hat Save oder Cancel und seine
                  // Busy- und Closing-Guards verarbeitet.
                  navigator.navigateBack(
                     owner = owner,
                     from = key,
                     reason = reason.toPopReason(),
                  )
               },
            )
         }

      }
   }
}

// Der Host ordnet dem fachlichen Abschluss die passende Rückwärtsanimation zu.
private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verdrahtet die sechs fachlichen Ziele, ihre ViewModels
 * und Callbacks. NavigationState hält drei Historien und die Auswahl;
 * MultiNavigator prüft Besitzer und auslösenden Besuch vor jeder Operation.
 * NavigationEntries dekoriert alle Historien dauerhaft, MultiNavDisplay
 * übernimmt Darstellung, Transitionen und Back. Die Listen-ViewModels leben
 * oberhalb der Ziele; Detail-ViewModels gehören ihrem konkreten Entry.
 * Die fachlichen Koin-Parameter bleiben die jeweiligen IDs. Person -> Fahrzeug
 * bleibt im People-Stack. Fahrzeug-Back kehrt zur unveränderten Person zurück.
 * Personen-/Fahrzeugauswahl in Formularen bleibt fachliche UI.
 * Save und Cancel werden zuerst im Feature verarbeitet; Busy-Guards,
 * Bildsession und NavigationBackHandler bleiben in den Adaptern.
 * Erst ein akzeptiertes Closing meldet SAVE beziehungsweise CANCEL.
 * Der MultiNavigator führt keine Fachlogik aus. Snackbar-State
 * und Controller-Scope überleben Ziel- und Bereichswechsel. Actions behalten
 * Listen-ViewModel und Entitäts-ID. Nur der aktive Entry zeigt einen Host;
 * beim Hostwechsel startet dessen akzeptierter Material-Timeout neu.
 * Scaffolds, FAB, BottomNavigation, IME und Insets bleiben bei den Adaptern.
 */
```

## AppNavigation: A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `b9b5818d83a9cc53aef7d00272f34886f9e3785900adf52386ca3ef6ca4553b3`.
Lernziel: Keys, EntryProvider, Koin-ViewModels, Snackbar und fachliche Callbacks lokal mit Shared verbinden.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }

   // Das Listen-ViewModel liegt oberhalb der Entries. Beim Aktivieren der Liste
   // startet der Adapter einen neuen Read.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Liste
   // und Editor erhalten.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   // Der Provider übersetzt fachliche Keys in UI.
   // Shared verwaltet den Backstack.
   val provider = entryProvider<NavKey> {
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onConfirmRemove = { message, actionLabel, personId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     // Die Aktion verwendet die bestätigte ID
                     // auch nach einem Zielwechsel.
                     peopleViewModel.onIntent(
                        PeopleIntent.ConfirmRemove(personId),
                     )
                  },
               )
            },
            onNavigateTo = { personId ->
               navigator.navigateTo(
                  from = key,
                  destination = PersonKey(personId = personId),
               )
            },
         )
      }

      entry<PersonKey> { key ->
         // Jeder Editor-Visit erhält sein ViewModel aus dem
         // ViewModelStore seines Entry.
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }

         PersonAdapter(
            viewModel = personViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onNavigateBack = { reason ->
               // Der Effect meldet abgeschlossenes Speichern
               // oder akzeptiertes Abbrechen.
               navigator.navigateBack(
                  from = key,
                  reason = reason.toPopReason(),
               )
            },
         )
      }
   }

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

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verbindet Keys, ViewModels, Adapter und Host-Callbacks.
 * SingleNavigationState besitzt Zustand, SingleNavigator Operationen
 * und Guards. Das Listen-ViewModel lebt oberhalb der Ziele;
 * der Editor gehört seinem Entry. Snackbar-State und Controller-Scope
 * überleben Zielwechsel. Nur der aktive Besuch komponiert einen Host;
 * dessen Timeout startet beim Hostwechsel neu. Eine Löschbestätigung behält
 * Listen-ViewModel und Person-ID. Erst ihre Action sendet ConfirmRemove;
 * Ablauf und Dismiss verändern keine Daten. REST, One-Shot Reads
 * und Serverbilder bleiben in ihren bestehenden Datenports und Use Cases.
 * Der Navigator kennt weder Netzwerk noch Bildsession-Regeln. Toolbar-Save,
 * System-Back-Cancel und Closing-Guards bleiben beim Feature.
 */
```

## AppNavigation: A5_11_NewsApiRetrofit

Projekt: A5_11_NewsApiRetrofit
Pfad: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `b8e1398e1cd63772a9f28d7610d459129303c0b18274d74c7ef2592c6877e1bd`.
Lernziel: Keys, EntryProvider, Koin-ViewModels, Snackbar und fachliche Callbacks lokal mit Shared verbinden.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.article.comp.ArticleAdapter
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.articles.comp.ArticlesAdapter
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {

   // Der Host hält Navigationszustand und Navigator oberhalb
   // der einzelnen Entries.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Die Listen-ViewModels bleiben bei Artikel-Visits und Tabwechseln erhalten.
   val newsViewModel = koinViewModel<NewsViewModel>()
   val articlesViewModel = koinViewModel<ArticlesViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Listen
   // und Artikeldetails erhalten.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Der Effekt protokolliert die anfänglichen
   // oder wiederhergestellten Backstacks.
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Der Owner bestimmt den Backstack, für den dieser EntryProvider arbeitet.
   // Die Callbacks behalten diesen Owner auch bei einem späteren Tabwechsel.
   MultiNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
   ) { owner ->
      entryProvider {
         entry<NewsKey> { key ->
            NewsAdapter(
               viewModel = newsViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onError = snackbarController::showError,
               onNavigateToArticle = { article ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = ArticleKey(
                        article = article,
                        allowSave = true,
                     ),
                  )
               },
            )
         }
         entry<ArticlesKey> { key ->
            ArticlesAdapter(
               viewModel = articlesViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onConfirmRemove = { message, actionLabel, url ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     // Die Bestätigung behält die ursprüngliche URL
                     // auch nach einem Tabwechsel.
                     onAction = { articlesViewModel.onIntent(ArticlesIntent.ConfirmRemove(url)) },
                  )
               },
               onNavigateToArticle = { article ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = ArticleKey(
                        article = article,
                        allowSave = false,
                     ),
                  )
               },
            )
         }
         entry<ArticleKey> { key ->
            // Der Decorator stellt den ViewModelStore dieses Visits bereit.
            // Der Key liefert das fachliche Modell als Koin-Parameter
            // für diesen Visit.
            val viewModel = koinViewModel<ArticleViewModel> { parametersOf(key.article) }
            ArticleAdapter(
               viewModel = viewModel,
               allowSave = key.allowSave,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               entryId = key.entryId,
               onBack = { navigator.navigateBack(owner = owner, from = key) },
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
            )
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation ordnet NavKeys den Adaptern und ViewModels zu. Shared übernimmt
 * Backstacks, Decorators und Transitionen. MultiNavigationState hält die
 * Auswahl und den PopReason. MultiNavigator prüft Push und Pop beim Aufruf.
 *
 * Eine Tab-Auswahl wechselt den sichtbaren Backstack. Jeder Owner behält
 * seine Historie. Aktiv ist der oberste Entry des ausgewählten Backstacks.
 * Ein verdeckter Entry bleibt in seiner Historie, ebenso wie die Entries
 * eines inaktiven Owners. Tabwechsel erhalten deren Stores. Ein Pop entfernt
 * einen Entry und ermöglicht die Freigabe seines ViewModelStore.
 *
 * Die Guard-Prüfung verlangt den ausgewählten Owner und den aktiven Visit.
 * Das schützt auch vor verspäteten Callbacks aus ausgehenden Entries. Eine
 * Snackbar-Aktion zum Löschen bindet dagegen die ursprüngliche Artikel-URL
 * und meldet die Bestätigung an das Listen-ViewModel.
 *
 * SnackbarHostState und Controller-Scope leben oberhalb der Ziele. Der aktive
 * Adapter stellt den Host im lokalen Scaffold bereit. Beim Hostwechsel kann
 * die aktuelle Meldung erneut angezeigt werden. Das Layout bleibt beim Adapter.
 *
 * Save schreibt lokal und meldet Erfolg oder Fehler, während der Visit offen
 * bleibt. Zurück verwendet PopReason.CANCEL. System Back poppt Details und
 * wählt am Root Entry des zweiten Tabs den Start-Tab. Am Start-Root kann
 * MultiNavDisplay die Activity beenden. Predictive Back zeigt eine Vorschau.
 * Erst die abgeschlossene Geste führt die Zurück-Operation aus.
 *
 * Lernziele
 * - Auswahl des Backstacks, aktiven Visit und verdeckte Entries unterscheiden.
 * - Einen Navigations-Effect mit Owner und auslösendem Key verbinden.
 * - Serialisierte Keys und Saveable State von ViewModel-Instanzen
 *    unterscheiden.
 * - Den Root-Schutz und die Wirkung von Predictive Back am Display erklären.
 */
```

## AppNavigation: A5_12_NewsApiPagingRetrofit

Projekt: A5_12_NewsApiPagingRetrofit
Pfad: [A5_12_NewsApiPagingRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_12_NewsApiPagingRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 7b.4, geprüfter Arbeitsstand auf Basis 61f1feb3; SHA-256: `c4ab1bf80ca53639601556c25afa9cdb912d1468fbc52014884148b4d24d47da`.
Lernziel: Keys, EntryProvider, Koin-ViewModels, Snackbar und fachliche Callbacks lokal mit Shared verbinden.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.article.comp.ArticleAdapter
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.articles.comp.ArticlesAdapter
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {

   // Separate state ownership from navigation rules; both live above the destinations.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // List ViewModels live above the navigation, so they survive tab changes.
   // NewsViewModel also retains cachedIn pages; navigation never resubmits its query.
   val newsViewModel = koinViewModel<NewsViewModel>()
   val articlesViewModel = koinViewModel<ArticlesViewModel>()

   // Common Snackbar state; the controller survives destination and tab changes.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Log the initial (or restored) state of every back stack once.
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Bind each provider to its stack owner, including hidden stacks.
   MultiNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
   ) { owner ->
      entryProvider {
         entry<NewsKey> { key ->
            NewsAdapter(
               viewModel = newsViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onError = snackbarController::showError,
               onNavigateToArticle = { article ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = ArticleKey(
                        article = article,
                        allowSave = true,
                     ),
                  )
               },
            )
         }
         entry<ArticlesKey> { key ->
            ArticlesAdapter(
               viewModel = articlesViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onConfirmRemove = { message, actionLabel, url ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { articlesViewModel.onIntent(ArticlesIntent.ConfirmRemove(url)) },
                  )
               },
               onNavigateToArticle = { article ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = ArticleKey(
                        article = article,
                        allowSave = false,
                     ),
                  )
               },
            )
         }
         entry<ArticleKey> { key ->
            // Detail ViewModel belongs to this entry (ViewModelStore decorator).
            val viewModel = koinViewModel<ArticleViewModel> { parametersOf(key.article) }
            ArticleAdapter(
               viewModel = viewModel,
               allowSave = key.allowSave,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               entryId = key.entryId,
               onBack = { navigator.navigateBack(owner = owner, from = key) },
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
            )
         }
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation beschreibt nur die App: welche ViewModels, welche Snackbar und
 * welcher Key welchen Adapter zeigt. NavigationEntries dekoriert die Stacks;
 * MultiNavDisplay zeigt die Entries mit Transitionen und System Back an.
 * NavigationState besitzt Stacks, Tab und PopReason, MultiNavigator Operationen und Guards.
 * Der MultiNavigator bleibt hier in der UI-Anbindung;
 * fachliche ViewModels erhalten keine Navigationsabhängigkeit.
 *
 * Die Listen-ViewModels leben oberhalb der Navigation. Eine Snackbar-Action behält
 * ihr ursprüngliches ArticlesViewModel und die konkrete Artikel-URL.
 * MultiNavigator prüft Besitzer und Stack-Ende erst beim Callback-Aufruf;
 * ein später Effect eines ausgehenden Tabs verändert keinen der Stacks.
 * ArticleViewModel gehört seinem Entry und wird erst beim Pop entsorgt.
 *
 * Snackbar-State und Controller-Scope leben oberhalb der Ziele. Nur der aktive
 * Entry komponiert einen Host. Beim Hostwechsel startet dessen Timeout erneut;
 * Nachricht, Queue und Action bleiben erhalten. Layout und IME gehören den Adaptern.
 * News-Save bleibt offen; Back verwendet CANCEL, akzeptierter Save-Pop wäre SAVE.
 * Ein Abbruch von Predictive Back verändert weder Stack noch Pop-Grund.
 * add, remove und logNavigationOperation protokollieren jede Stackänderung und
 * jeden Tabwechsel in Logcat (Tag "<-AppNavigation").
 */
```

## Technische Tests und Fixtures

Technische Tests liegen in Shared. App-spezifische Pfade, fachliches Closing, Snackbar/Scaffold und Paging bleiben in den Anwendungen. Kein interner Konstruktor oder Setter wird für App-Tests geöffnet. [Ursprüngliche Testzuordnung und aktueller Nachfolger](SharedNavigationMigrationPlan.md).

## BackStackOperationsTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `ae6ae5addc0ac5636be6789669faf3d100edd0f56455f2173a589cfa1d8d6a2b`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation

import android.app.Application
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.util.UUID

// Die gemeinsamen Backstack-Operationen lassen sich mit einfachen Listen
// und technischen Keys prüfen.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BackStackOperationsTest {
   @Serializable
   private data object FirstRoot : NavKey

   @Serializable
   private data object SecondRoot : NavKey

   @Serializable
   private data object ThirdRoot : NavKey

   @Serializable
   private data class Visit(
      val entityId: String,
      val entryId: String = UUID.randomUUID().toString(),
   ) : NavKey

   @Before
   fun setUp() {
      Alog.set(useAndroidLog = true, isDebug = true)
      ShadowLog.clear()
   }

   @After
   fun tearDown() {
      Alog.reset()
      ShadowLog.clear()
   }

   @Test
   fun everyRootSurvivesRepeatedRootPops() {
      val roots = listOf(FirstRoot, SecondRoot, ThirdRoot)
      val histories = roots.associateWith { mutableListOf<NavKey>(it) }
      histories.forEach { (root, history) ->
         remove(history)
         remove(history)
         assertEquals(listOf(root), history)
      }
   }

   @Test
   fun pushAndPopChangeOnlyTheGivenHistory_andProtectEveryRoot() {
      val first = mutableListOf<NavKey>(FirstRoot)
      val second = mutableListOf<NavKey>(SecondRoot)
      val third = mutableListOf<NavKey>(ThirdRoot)
      val firstVisit = Visit(entityId = "entity")
      val secondVisit = Visit(entityId = "entity")

      add(destination = firstVisit, backStack = first)
      add(destination = secondVisit, backStack = second)
      remove(first)
      assertEquals(listOf(FirstRoot), first)
      assertEquals(listOf(SecondRoot, secondVisit), second)
      assertEquals(listOf(ThirdRoot), third)

      remove(first)
      remove(second)
      remove(second)
      remove(third)
      assertEquals(listOf(FirstRoot), first)
      assertEquals(listOf(SecondRoot), second)
      assertEquals(listOf(ThirdRoot), third)
   }

   @Test
   fun nestedVisitsPopInReverseOrder() {
      val history = mutableListOf<NavKey>(FirstRoot)
      val first = Visit(entityId = "first")
      val second = Visit(entityId = "second")

      add(destination = first, backStack = history)
      add(destination = second, backStack = history)
      assertEquals(listOf(FirstRoot, first, second), history)
      remove(history)
      assertEquals(first, history.last())
      remove(history)
      assertEquals(listOf(FirstRoot), history)
   }

   @Test
   fun repeatedEntityVisitsInDifferentHistoriesRemainIndependent() {
      val first = mutableListOf<NavKey>(FirstRoot)
      val second = mutableListOf<NavKey>(SecondRoot)
      val parent = Visit(entityId = "parent")
      val fromFirst = Visit(entityId = "same")
      val fromSecond = Visit(entityId = "same")

      add(destination = parent, backStack = first)
      add(destination = fromFirst, backStack = first)
      add(destination = fromSecond, backStack = second)
      assertNotEquals(fromFirst.entryId, fromSecond.entryId)
      assertNotEquals(fromFirst, fromSecond)

      remove(first)
      assertEquals(parent, first.last())
      assertEquals(fromSecond, second.last())

      val reopened = Visit(entityId = "parent")
      add(destination = reopened, backStack = first)
      assertNotEquals(parent, reopened)
      remove(first)
      assertEquals(parent.copy(), first.last())
      assertEquals(fromSecond, second.last())
      remove(first)
      remove(first)
      assertEquals(listOf(FirstRoot), first)
   }

   @Test
   fun serializedVisitKeepsValueAndEntryIdentity_withoutBecomingANewVisit() {
      val visit = Visit(entityId = "same")
      val restored = Json.decodeFromString<Visit>(Json.encodeToString(visit))
      assertEquals(visit, restored)
      assertNotSame(visit, restored)
      assertEquals(visit.entryId, restored.entryId)
      assertNotEquals(visit, Visit(entityId = "same"))

      val history = mutableListOf<NavKey>(FirstRoot)
      add(destination = visit, backStack = history)
      add(destination = Visit(entityId = "same"), backStack = history)
      remove(history)
      assertEquals(restored, history.last())
      remove(history)
      remove(history)
      assertEquals(listOf(FirstRoot), history)
   }

   @Test
   fun loggingIncludesOperationVisitAndResultingStack_andTheIgnoredRoot() {
      val history = mutableListOf<NavKey>(FirstRoot)
      val visit = Visit(entityId = "entity")
      add(destination = visit, backStack = history)
      remove(history)
      remove(history)

      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any {
         it.contains("add:") && it.contains(visit.entryId) && it.contains("stack(2)")
      })
      assertTrue(logs.any {
         it.contains("pop:") && it.contains(visit.entryId) && it.contains("stack(1)")
      })
      assertTrue(logs.any {
         it.contains("pop ignored - root remains") && it.contains("stack(1)")
      })
   }
}

/*
 * Didaktik und Lernziele
 *
 * Gemeinsame Stack-Operationen benötigen keine App-Keys oder Fachmodelle.
 * Drei technische Roots prüfen unabhängige Historien und Root-Schutz.
 * entityId bezeichnet den Inhalt, entryId einen konkreten Besuch.
 * JSON-Roundtrip prüft Wertgleichheit einschließlich Besuchsidentität.
 * Dieselben Tests sichern die Operationen für Single und Multiple ab. Logging
 * und resultierende Stack-Größe sind Teil der technischen Beobachtbarkeit.
 * Die Tests sind in Shared zentralisiert.
 */
```

## MultiNavigationStateTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `be729990c44856c8f6868ddf2e64592bd87a650d71bddf5d4a3f1ee85912f02f`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Der Test prüft die Zustandsabfragen und die öffentliche
// Ansicht der Backstacks.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MultiNavigationStateTest {
   private data class VisitKey(
      val id: String,
      val entryId: String,
   ) : NavKey
   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()

   private fun stacks(): Map<TopLevelKey, MutableList<NavKey>> =
      topLevelKeys.associateWith { mutableStateListOf<NavKey>(it) }

   @Test fun startsOnTheStartTab_withOneRootPerStack() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(home))
      assertTrue(topLevelKeys.size >= 2)
      assertSame(home, state.startTopLevel)
      assertSame(home, state.selectedTopLevel)
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      assertSame(state.stackFor(home), state.backStack)
   }

   @Test fun savedKeySelectsItsOwnStack() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(other))
      assertSame(other, state.selectedTopLevel)
      assertSame(home, state.startTopLevel)
      assertEquals(listOf(other), state.backStack)
   }

   @Test fun ownerQueriesKeepIndependentHistories() {
      val stacks = stacks()
      val first = VisitKey(id = "same article", entryId = "first")
      val second = VisitKey(id = "same article", entryId = "second")
      stacks.getValue(home).add(first)
      stacks.getValue(other).add(second)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = mutableStateOf<TopLevelKey>(home))
      assertEquals(listOf(home, first), state.stackFor(home))
      assertEquals(listOf(other, second), state.stackFor(other))
      assertEquals(first, state.backStack.last())
   }

   @Test fun activityRequiresSelectedOwnerAndValueEqualTopVisit() {
      val stacks = stacks()
      val visit = VisitKey(id = "article", entryId = "visit")
      stacks.getValue(home).add(visit)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = mutableStateOf<TopLevelKey>(home))
      assertTrue(state.isActive(owner = home, key = visit.copy()))
      assertFalse(state.isActive(owner = home, key = home))
      assertFalse(state.isActive(owner = other, key = visit))
      assertFalse(state.isActive(owner = other, key = other))
      assertFalse(state.isActive(owner = home, key = visit.copy(entryId = "older visit")))
   }

   @Test fun activityReadsTheCurrentSelectionAndStackEnd() {
      val stacks = stacks()
      val selection = mutableStateOf<TopLevelKey>(home)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = selection)
      val visit = VisitKey(id = "article", entryId = "visit")
      assertTrue(state.isActive(owner = home, key = home))
      stacks.getValue(home).add(visit)
      assertFalse(state.isActive(owner = home, key = home))
      assertTrue(state.isActive(owner = home, key = visit))
      selection.value = other
      assertFalse(state.isActive(owner = home, key = visit))
      assertTrue(state.isActive(owner = other, key = other))
   }

   @Test fun publicStackViewsAreStableAndCannotBeMutated() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(home))
      val view = state.stackFor(home)
      assertSame(view, state.stackFor(home))
      assertSame(view, state.backStack)
      assertThrows(UnsupportedOperationException::class.java) {
         (view as MutableList<NavKey>).clear()
      }
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun liveViewsPreserveSnapshotReadsForDerivedState() {
      val stacks = stacks()
      val selection = mutableStateOf<TopLevelKey>(home)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks, selectedTopLevelState = selection)
      val top = derivedStateOf { state.backStack.last() }
      val view = state.backStack
      assertEquals(home, top.value)
      val visit = VisitKey(id = "article", entryId = "visit")
      stacks.getValue(home).add(visit)
      assertEquals(visit, top.value)
      assertEquals(listOf(home, visit), view)
      selection.value = other
      assertEquals(other, top.value)
   }

   @Test fun selectionDoesNotDependOnTheOrderOfStackEntries() {
      val selection = mutableStateOf<TopLevelKey>(other)
      val state = MultiNavigationState(topLevelKeys = topLevelKeys,
         backStacks = stacks().entries.reversed().associate { it.toPair() },
         selectedTopLevelState = selection,
      )
      assertSame(other, state.selectedTopLevel)
      assertEquals(listOf(other), state.backStack)
      assertSame(home, state.startTopLevel)
      assertSame(other, selection.value)
   }

   @Test fun initialPopReasonIsCancelEvenWithRestoredSelection() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys, backStacks = stacks(), selectedTopLevelState = mutableStateOf<TopLevelKey>(other))
      assertEquals(PopReason.CANCEL, state.popReason)
   }
   @Test fun publicConfigurationIsAnImmutableCopy_andTwoStacksRemainIndependent() {
      val configured = mutableListOf<TopLevelKey>(FirstKey, SecondKey)
      val state = MultiNavigationState(
         topLevelKeys = configured,
         backStacks = configured.associateWith { mutableStateListOf<NavKey>(it) },
         selectedTopLevelState = mutableStateOf<TopLevelKey>(FirstKey),
      )
      configured.clear()
      assertEquals(listOf(FirstKey, SecondKey), state.topLevelKeys)
      assertThrows(UnsupportedOperationException::class.java) {
         (state.topLevelKeys as MutableList<TopLevelKey>).clear()
      }
      val navigator = MultiNavigator(state)
      val visit = DetailKey(id = "two-stack")
      assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = visit))
      navigator.selectTab(SecondKey)
      assertEquals(listOf(SecondKey), state.backStack)
      assertEquals(listOf(FirstKey, visit), state.stackFor(FirstKey))
   }

}

/*
 * Didaktik und Lernziele
 *
 * MultiNavigationState beschreibt Zustand: Startseite,
 * gespeicherter TopLevelKey, Backstacks je Owner, aktiver Entry und PopReason.
 * Die Tests brauchen keine UI, Navigationseffekte, ViewModels oder Persistenz.
 * Wertgleiche wiederhergestellte Besuche bleiben aktiv; neue Besuchs-IDs nicht.
 * Die schreibgeschützten Ansichten bleiben an den Compose-Zustand gebunden.
 */
```

## MultiNavigatorTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `a9aced699a158c3d0eb8cbb89b6d7a138a97d0ade3bd2dbb131da719fa028da1`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.util.UUID

// Die Tests prüfen Navigationsregeln anhand des Backstack-Zustands.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MultiNavigatorTest {

   // Zwei Besuche derselben Entität unterscheiden sich durch ihre entryId.
   private data class VisitKey(
      val id: String,
      val entryId: String = UUID.randomUUID().toString(),
   ) : NavKey

   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()

   // Die Backstacks folgen dem Aufbau von rememberMultiNavigationState
   // und verwenden einfache Listen.
   private fun newState(selected: TopLevelKey = home) = MultiNavigationState(topLevelKeys = topLevelKeys,
      backStacks = topLevelKeys.associateWith { mutableListOf<NavKey>(it) },
      selectedTopLevelState = mutableStateOf(selected),
   )

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun tabChangeKeepsTheDetailEntryOfTheOtherStack() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")

      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.selectTab(other)
      assertEquals(listOf(other), state.backStack)

      navigator.selectTab(home)
      assertEquals(listOf(home, visit), state.backStack)
   }

   @Test fun navigationFromACoveredEntryIsIgnored() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val first = VisitKey(id = "a")

      assertTrue(navigator.navigateTo(owner = home, from = home, destination = first))
      // Der zweite Klick geht noch vom Listen-Entry aus, obwohl das Detail
      // bereits darüber liegt.
      assertFalse(navigator.navigateTo(owner = home, from = home, destination = VisitKey(id = "a")))
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun lateEffectOfAnOutgoingTab_cannotPushIntoAnyStack() {
      val state = newState()
      val navigator = MultiNavigator(state)
      navigator.selectTab(other)

      // Das Root Entry liegt weiterhin oben in seinem Backstack.
      // Der zugehörige Tab ist inzwischen inaktiv.
      assertFalse(navigator.navigateTo(owner = home, from = home, destination = VisitKey(id = "late")))

      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      navigator.selectTab(home)
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun outgoingDetailEntry_cannotPopAfterTabChange() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.selectTab(other)

      assertFalse(navigator.navigateBack(owner = home, from = visit))
      assertEquals(listOf(home, visit), state.stackFor(home))
   }

   @Test fun isActiveRequiresSelectedOwnerAndTopOfOwnerStack() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = visit)

      assertTrue(state.isActive(owner = home, key = visit))
      // Entry verdeckt
      assertFalse(state.isActive(owner = home, key = home))
      // Falscher Owner
      assertFalse(state.isActive(owner = other, key = visit))

      navigator.selectTab(other)
      // Owner ist nicht ausgewählt
      assertFalse(state.isActive(owner = home, key = visit))
      assertTrue(state.isActive(owner = other, key = other))
   }

   @Test fun oldVisitCannotCloseAReopenedVisit_andARestoredEqualVisitCanClose() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val old = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = old)
      navigator.navigateBack(owner = home, from = old)
      val current = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = current)

      assertFalse(navigator.navigateBack(owner = home, from = old, reason = PopReason.SAVE))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home, current), state.backStack)
      assertTrue(navigator.navigateBack(owner = home, from = current.copy()))
   }

   @Test fun equalKeysInDifferentStacksStillRequireTheSelectedOwner() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.selectTab(other)
      navigator.navigateTo(owner = other, from = other, destination = visit.copy())

      assertFalse(navigator.navigateBack(owner = home, from = visit))
      assertEquals(listOf(home, visit), state.stackFor(home))
      assertTrue(navigator.navigateBack(owner = other, from = visit.copy()))
      assertEquals(listOf(other), state.backStack)
   }

   @Test fun navigateBackPopsOnlyTheTopEntry_andStoresThePopReason() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val first = VisitKey(id = "a")
      val second = VisitKey(id = "b")
      navigator.navigateTo(owner = home, from = home, destination = first)
      navigator.navigateTo(owner = home, from = first, destination = second)

      assertFalse(navigator.navigateBack(owner = home, from = first))
      assertEquals(listOf(home, first, second), state.backStack)

      assertTrue(navigator.navigateBack(owner = home, from = second, reason = PopReason.SAVE))
      assertEquals(PopReason.SAVE, state.popReason)
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun navigateBackNeverRemovesTheRoot() {
      val state = newState()
      val navigator = MultiNavigator(state)

      assertFalse(navigator.navigateBack(owner = home, from = home))
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun systemBackPopsTheVisibleStack_andReturnsFalseAtTheStartRoot() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "a")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit, reason = PopReason.SAVE)
      navigator.navigateTo(owner = home, from = home, destination = VisitKey(id = "b"))

      assertTrue(navigator.onSystemBack())
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home), state.backStack)

      // Am Root Entry des Start-Tabs meldet der Navigator false,
      // damit der Aufrufer die Activity beenden kann.
      assertFalse(navigator.onSystemBack())
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun systemBackOnAnotherTabPopsItsOwnStackFirst() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val homeVisit = VisitKey(id = "h")
      val otherVisit = VisitKey(id = "o")
      navigator.navigateTo(owner = home, from = home, destination = homeVisit)
      navigator.selectTab(other)
      navigator.navigateTo(owner = other, from = other, destination = otherVisit)

      assertTrue(navigator.onSystemBack())
      assertSame(other, state.selectedTopLevel)
      assertEquals(listOf(other), state.stackFor(other))
      assertEquals(listOf(home, homeVisit), state.stackFor(home))
   }

   @Test fun systemBackAtAnotherRootReturnsToTheStartTab_withoutClearingStacks() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val homeVisit = VisitKey(id = "h")
      navigator.navigateTo(owner = home, from = home, destination = homeVisit)

      topLevelKeys.drop(1).forEach { tab ->
         navigator.selectTab(tab)
         assertTrue(navigator.onSystemBack())
         assertSame(home, state.selectedTopLevel)
         assertEquals(listOf(tab), state.stackFor(tab))
         assertEquals(listOf(home, homeVisit), state.backStack)
      }
   }

   @Test fun tabChangeAndBackToStartAreLogged() {
      val state = newState()
      val navigator = MultiNavigator(state)

      navigator.selectTab(other)
      navigator.onSystemBack()

      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("select tab: $other") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("back to start from $other") })
   }

   @Test fun rejectedCallbacksDoNotChangeAnExistingSaveReason() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val old = VisitKey(id = "article")
      navigator.navigateTo(owner = home, from = home, destination = old)
      assertTrue(navigator.navigateBack(owner = home, from = old, reason = PopReason.SAVE))
      val current = VisitKey(id = "article")
      assertTrue(navigator.navigateTo(owner = home, from = home, destination = current))
      assertFalse(navigator.navigateBack(owner = home, from = old, reason = PopReason.CANCEL))
      assertFalse(navigator.navigateTo(owner = home, from = old, destination = VisitKey(id = "late")))
      assertEquals(PopReason.SAVE, state.popReason)
      assertEquals(listOf(home, current), state.backStack)
   }

   @Test fun rootPopWithSaveReasonIsRejectedWithoutChangingTheReason() {
      val state = newState()
      val navigator = MultiNavigator(state)
      assertFalse(navigator.navigateBack(owner = home, from = home, reason = PopReason.SAVE))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(home), state.backStack)
   }

   @Test fun acceptedCancelAndSystemBackKeepTheirExistingReasonRules() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "article")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit, reason = PopReason.SAVE)
      navigator.navigateTo(owner = home, from = home, destination = visit.copy(entryId = "next"))
      assertTrue(navigator.navigateBack(owner = home, from = state.backStack.last(), reason = PopReason.CANCEL))
      assertEquals(PopReason.CANCEL, state.popReason)
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit, reason = PopReason.SAVE)
      // System Back setzt auch am Root Entry CANCEL,
      // bevor der Navigator false zurückgibt.
      assertFalse(navigator.onSystemBack())
      assertEquals(PopReason.CANCEL, state.popReason)
   }

   @Test fun selectingTheCurrentTabDoesNotResetItsHistoryOrPopReason() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "article")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit, reason = PopReason.SAVE)
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.selectTab(home)
      assertEquals(listOf(home, visit), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun initialPushAndPopUseTheExistingLogger() {
      val state = newState()
      val navigator = MultiNavigator(state)
      val visit = VisitKey(id = "article")
      navigator.logStacks("initial")
      navigator.navigateTo(owner = home, from = home, destination = visit)
      navigator.navigateBack(owner = home, from = visit)
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("initial $home") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("add: $visit") && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop: $visit") && it.contains("stack(1)") })
   }

}

/*
 * Didaktik und Lernziele
 *
 * MultiNavigator wird mit MultiNavigationState, einfachen Listen und
 * MutableState<TopLevelKey> geprüft. Die Tests prüfen Owner- und Visit-Guards,
 * unabhängige Backstacks, Root-Schutz, PopReason und System Back.
 * Verspätete Callbacks ändern einen gespeicherten SAVE-Grund nicht.
 * Erneute Tab-Auswahl erhält den Backstack.
 * Die Tests prüfen außerdem Logeinträge zum Anfangszustand, zu Push und Pop.
 * Reine Zustandsabfragen prüft MultiNavigationStateTest.
 */
```

## RememberNavKeyTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `5adb2e484ba1c6df7608c1139489add181d61934a5420f9bc168f1af5679dbcc`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import android.app.Application
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RememberNavKeyTest {
   @get:Rule val compose = createComposeRule()

   private val serializer = TopLevelKeyStateSerializer(topLevelKeys)

   @Test fun allThreeTopLevelKeysRoundTripThroughTheProductionSavedStateSerializer() {
      for (key in topLevelKeys) {
         val saved = encodeToSavedState(serializer, key)
         assertSame(key, decodeFromSavedState(serializer, saved))
         // JSON enthält den konkreten Klassennamen. Anschließend prüfen wir
         // die Rückwandlung in denselben Key.
         val json = Json.encodeToString(serializer, key)
         assertTrue(json.contains(key.javaClass.name))
         assertFalse(json.contains("index", ignoreCase = true))
         assertSame(key, Json.decodeFromString(serializer, json))
      }
   }

   @Test fun aRestoredDetailKeyFallsBackToTheStartDestination() {
      val detail = DetailKey(id = "car")
      val saved = encodeToSavedState(NavKeySerializer<NavKey>(), detail)
      assertSame(topLevelKeys.first(), decodeFromSavedState(serializer, saved))
   }

   @Test fun selectedPeopleKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = ThirdKey, selected = FirstKey)
   }

   @Test fun selectedCarsKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = FirstKey, selected = SecondKey)
   }

   @Test fun selectedTestDrivesKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = SecondKey, selected = ThirdKey)
   }

   private fun assertSelectionRestores(
      initial: TopLevelKey,
      selected: TopLevelKey,
   ) {
      val restoration = StateRestorationTester(compose)
      lateinit var selection: MutableState<TopLevelKey>
      restoration.setContent { selection = rememberNavKey(initialKey = initial, topLevelKeys = topLevelKeys) }
      compose.runOnIdle {
         assertSame(initial, selection.value)
         selection.value = selected
      }
      lateinit var original: MutableState<TopLevelKey>
      compose.runOnIdle { original = selection }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, selection)
         assertSame(selected, selection.value)
      }
   }

   @Test fun anUnconfiguredReadableTopLevelKeyFallsBackToTheFirstConfiguredKey() {
      val serializer = TopLevelKeyStateSerializer(listOf(FirstKey, SecondKey))
      val saved = encodeToSavedState(NavKeySerializer<NavKey>(), ThirdKey)
      assertSame(FirstKey, decodeFromSavedState(serializer, saved))
   }

   @Test fun malformedSavedSelectionIsNotSilentlyReplaced() {
      assertThrows(kotlinx.serialization.SerializationException::class.java) {
         Json.decodeFromString(TopLevelKeyStateSerializer(topLevelKeys), "{")
      }
   }

   @Test fun emptyConfigurationIsRejected() {
      assertThrows(IllegalArgumentException::class.java) {
         compose.setContent { rememberMultiNavigationState(topLevelKeys = emptyList()) }
      }
   }

   @Test fun duplicateConfigurationIsRejected() {
      assertThrows(IllegalArgumentException::class.java) {
         compose.setContent { rememberMultiNavigationState(topLevelKeys = listOf(FirstKey, FirstKey)) }
      }
   }

   @Test fun changedStaticConfigurationIsRejected() {
      val keys = androidx.compose.runtime.mutableStateOf(topLevelKeys)
      compose.setContent { rememberMultiNavigationState(topLevelKeys = keys.value) }
      compose.runOnIdle { keys.value = listOf(FirstKey, SecondKey) }
      assertThrows(IllegalArgumentException::class.java) { compose.waitForIdle() }
   }

}

/*
 * Didaktik und Lernziele
 *
 * Alle drei Top-Level-Keys durchlaufen den produktiven Serializer.
 * StateRestorationTester stellt die Auswahl in einer neuen State-Instanz
 * wieder her. Der Test prüft auch den Rückfall zur Startdestination
 * bei einem unbekannten Key. Die Wiederherstellung der Backstacks prüft
 * MultiNavigationRestorationTest.
 */
```

## TopLevelKeyTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `3479dc62fa6f2e86710b87cad61cb366770179e4409d9e64fceaaf2cf2710105`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// topLevelKeys liefert die Beschreibungen der Tabs
// und die Zuordnung zu den Backstacks.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TopLevelKeyTest {

   @Test fun thereAreAtLeastTwoDistinctTabs() {
      assertTrue(topLevelKeys.size >= 2)
      assertEquals(topLevelKeys.size, topLevelKeys.toSet().size)
   }

   @Test fun everyTabHasItsOwnLabel_andAnIconWithPositiveDimensions() {
      assertEquals(topLevelKeys.size, topLevelKeys.map { it.labelRes }.toSet().size)
      topLevelKeys.forEach { key ->
         assertTrue("$key icon width", key.icon.defaultWidth.value > 0)
         assertTrue("$key icon height", key.icon.defaultHeight.value > 0)
      }
   }

   @Test fun firstKeyDefinesTheStartDestination_andEveryKeyOwnsAStack() {
      val state = MultiNavigationState(topLevelKeys = topLevelKeys,
         backStacks = topLevelKeys.associateWith { mutableListOf<androidx.navigation3.runtime.NavKey>(it) },
         selectedTopLevelState = androidx.compose.runtime.mutableStateOf(topLevelKeys.last()),
      )
      assertSame(topLevelKeys.first(), state.startTopLevel)
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
      assertSame(topLevelKeys.last(), state.selectedTopLevel)
   }
}

/*
 * Didaktik und Lernziele
 *
 * TopLevelKeys sind Navigationsziele und Beschreibung
 * der BottomNavigation zugleich. Der Test sichert eindeutige Tabs,
 * Texte und Icons sowie Startdestination und Stack-Zuordnung.
 * Reihenfolge und Serialisierung der konkreten Keys prüft NavigationKeysTest.
 */
```

## SingleNavigationStateTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt)
Version: AP 8b.1, Kommentarstand auf Basis `31869ef3`; SHA-256: `c88dffd5ce098faaa8a255c268157a2072cb11f111a7fc4a8a5b18c1424460a6`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class SingleNavigationStateTest {
   private fun newState() = SingleNavigationState(
      mutableBackStack = mutableStateListOf<NavKey>(RootKey),
   )

   @Test fun startsWithPeopleRootAndCancelReason() {
      val state = newState()
      assertEquals(listOf(RootKey), state.backStack)
      assertTrue(state.isActive(RootKey))
      assertEquals(PopReason.CANCEL, state.popReason)
   }

   @Test fun publicStackViewIsStableAndCannotBeMutated() {
      val state = newState()
      val view = state.backStack
      assertSame(view, state.backStack)
      assertThrows(UnsupportedOperationException::class.java) {
         (view as MutableList<NavKey>).clear()
      }
      assertEquals(listOf(RootKey), state.backStack)
   }

   @Test fun publicViewRemainsLiveAndPreservesSnapshotReads() {
      val state = newState()
      val view = state.backStack
      val top = derivedStateOf { view.last() }
      assertEquals(RootKey, top.value)
      val person = DetailKey(entityId = "person")
      state.mutableBackStack.add(person)
      assertSame(view, state.backStack)
      assertEquals(listOf(RootKey, person), view)
      assertEquals(person, top.value)
      assertFalse(state.isActive(RootKey))
      state.mutableBackStack.removeAt(1)
      assertEquals(RootKey, top.value)
      assertTrue(state.isActive(RootKey))
   }

   @Test fun activeVisitUsesRestoredValueEqualityIncludingEntryIdentity() {
      val state = newState()
      val person = DetailKey(entityId = "person")
      state.mutableBackStack.add(person)
      val restored = Json.decodeFromString<DetailKey>(Json.encodeToString(person))
      assertNotSame(person, restored)
      assertTrue(state.isActive(restored))
      assertFalse(state.isActive(DetailKey(entityId = "person")))
      assertFalse(state.isActive(RootKey))
   }

   @Test fun coveredAndRemovedVisitsAreInactive() {
      val state = newState()
      val first = DetailKey(entityId = "same")
      val second = DetailKey(entityId = "same")
      state.mutableBackStack.addAll(listOf(first, second))
      assertFalse(state.isActive(first))
      assertTrue(state.isActive(second))
      state.mutableBackStack.removeAt(2)
      assertFalse(state.isActive(second))
      assertTrue(state.isActive(first))
   }
}

/*
 * Didaktik und Lernziele
 *
 * Zustandstests prüfen die öffentliche, stabile und reaktive Ansicht.
 * Ein wertgleicher wiederhergestellter Key bezeichnet denselben Visit. Für den
 * aktiven Visit müssen sowohl die fachliche ID als auch die entryId passen.
 */
```

## SingleNavigatorTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `be0b048ab55050058bc3483e72cc8dc0d012eac332d73705a61b533d45ccc160`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SingleNavigatorTest {
   private val state = SingleNavigationState(
      mutableBackStack = mutableStateListOf<NavKey>(RootKey),
   )
   private val navigator = SingleNavigator(state)

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun pushAndSavePopChangeOnlyTheAcceptedVisit() {
      val visit = DetailKey(entityId = "person")
      assertTrue(navigator.navigateTo(from = RootKey, destination = visit))
      assertEquals(listOf(RootKey, visit), state.backStack)
      assertTrue(navigator.navigateBack(from = visit, reason = PopReason.SAVE))
      assertEquals(listOf(RootKey), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun coveredCallbacksCannotPushOrPop_andDoNotChangeSaveReason() {
      val first = DetailKey(entityId = "first")
      val second = DetailKey(entityId = "second")
      assertTrue(navigator.navigateTo(from = RootKey, destination = first))
      assertTrue(navigator.navigateTo(from = first, destination = second))
      state.popReason = PopReason.SAVE
      assertFalse(navigator.navigateTo(from = first, destination = DetailKey()))
      assertFalse(navigator.navigateBack(from = first, reason = PopReason.CANCEL))
      assertFalse(navigator.navigateTo(from = RootKey, destination = DetailKey()))
      assertEquals(listOf(RootKey, first, second), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun duplicatePushAndPopFromANoLongerActiveEntryAreRejected() {
      val first = DetailKey(entityId = "person")
      assertTrue(navigator.navigateTo(from = RootKey, destination = first))
      assertFalse(navigator.navigateTo(from = RootKey, destination = DetailKey()))
      assertTrue(navigator.navigateBack(from = first, reason = PopReason.SAVE))
      assertFalse(navigator.navigateBack(from = first, reason = PopReason.CANCEL))
      assertEquals(listOf(RootKey), state.backStack)
      assertEquals(PopReason.SAVE, state.popReason)
   }

   @Test fun oldVisitCannotCloseReopenedPerson_butItsRestoredCurrentKeyCan() {
      val old = DetailKey(entityId = "same")
      assertTrue(navigator.navigateTo(from = RootKey, destination = old))
      assertTrue(navigator.navigateBack(from = old))
      val current = DetailKey(entityId = "same")
      assertTrue(navigator.navigateTo(from = RootKey, destination = current))
      assertFalse(navigator.navigateBack(from = old, reason = PopReason.SAVE))
      assertFalse(navigator.navigateTo(from = old, destination = DetailKey()))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(RootKey, current), state.backStack)
      val restored = Json.decodeFromString<DetailKey>(Json.encodeToString(current))
      assertTrue(navigator.navigateBack(from = restored, reason = PopReason.SAVE))
      assertEquals(listOf(RootKey), state.backStack)
   }

   @Test fun cancelPopReturnsToTheCoveredVisit_andSetsCancelOnlyWhenAccepted() {
      val first = DetailKey(entityId = "first")
      val second = DetailKey(entityId = "second")
      assertTrue(navigator.navigateTo(from = RootKey, destination = first))
      assertTrue(navigator.navigateTo(from = first, destination = second))
      state.popReason = PopReason.SAVE
      assertTrue(navigator.navigateBack(from = second))
      assertEquals(listOf(RootKey, first), state.backStack)
      assertEquals(PopReason.CANCEL, state.popReason)
      assertTrue(state.isActive(first))
   }

   @Test fun rootPopWithEitherReasonIsRejectedWithoutChangingTheReason() {
      for (existing in PopReason.entries) {
         for (requested in PopReason.entries) {
            state.popReason = existing
            assertFalse(navigator.navigateBack(from = RootKey, reason = requested))
            assertEquals(listOf(RootKey), state.backStack)
            assertEquals(existing, state.popReason)
         }
      }
   }

   @Test fun systemBackPopsWithCancel_thenReturnsFalseWithoutChangingTheRootOrReason() {
      val visit = DetailKey(entityId = "person")
      assertTrue(navigator.navigateTo(from = RootKey, destination = visit))
      state.popReason = PopReason.SAVE
      assertTrue(navigator.onSystemBack())
      assertEquals(listOf(RootKey), state.backStack)
      assertEquals(PopReason.CANCEL, state.popReason)
      for (reason in PopReason.entries) {
         state.popReason = reason
         assertFalse(navigator.onSystemBack())
         assertEquals(listOf(RootKey), state.backStack)
         assertEquals(reason, state.popReason)
      }
   }

   @Test fun initialPushAndPopUseTheExistingLogger() {
      navigator.logStack("initial")
      val visit = DetailKey(entityId = "person")
      assertTrue(navigator.navigateTo(from = RootKey, destination = visit))
      assertTrue(navigator.navigateBack(from = visit))
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("initial: RootKey") && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("add:") && it.contains(visit.entryId) && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop:") && it.contains(visit.entryId) && it.contains("stack(1)") })
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der SingleNavigator besitzt Regeln,
 * keine fachlichen Speicher- oder Bildoperationen.
 * Tests prüfen Callbacks zum Ausführungszeitpunkt, Root-Schutz und Logging.
 * Anders als bei mehreren Backstacks verändert System Back an der Wurzel weder
 * Stack noch PopReason und meldet false an die Darstellung zurück.
 */
```

## AppBottomNavigationTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `4f81eb0ec3248a2dd296eeeef6058b789d7d2c025aee04192277a4f3d6aab7ce`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import android.app.Application
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

// Der Test verwendet nur die in Shared definierten TestKeys.
@RunWith(AndroidJUnit4::class)
class AppBottomNavigationTest {

   @get:Rule val compose = createComposeRule()

   private val context = ApplicationProvider.getApplicationContext<Application>()
   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()
   private fun label(key: TopLevelKey) = context.getString(key.labelRes)

   @Test fun rendersOneItemPerTopLevelKey() {
      compose.setContent { AppBottomNavigation(topLevelKeys = topLevelKeys, selectedTopLevel = home) {} }

      compose.onNodeWithTag("bottomNavigationBar").assertExists()
      topLevelKeys.forEach { compose.onNodeWithText(label(it)).assertExists() }
   }

   @Test fun marksOnlyTheSelectedKeyAsSelected() {
      compose.setContent { AppBottomNavigation(topLevelKeys = topLevelKeys, selectedTopLevel = other) {} }

      compose.onNodeWithText(label(other)).assertIsSelected()
      topLevelKeys.filter { it != other }.forEach {
         compose.onNodeWithText(label(it)).assertIsNotSelected()
      }
   }

   @Test fun clickReportsTheClickedKey_withoutChangingSelectionItself() {
      val clicks = mutableListOf<TopLevelKey>()
      compose.setContent { AppBottomNavigation(topLevelKeys = topLevelKeys, selectedTopLevel = home) { clicks += it } }

      compose.onNodeWithText(label(other)).performClick()
      // waitForIdle wartet auf die eingeplante Arbeit,
      // bevor die JUnit-Assertion die Klickliste liest.
      compose.waitForIdle()

      assertEquals(listOf(other), clicks)
      // Die Auswahl wechselt erst, wenn der Aufrufer
      // einen anderen Key übergibt.
      compose.onNodeWithText(label(home)).assertIsSelected()
   }
   @Test fun configuredOrderIsRendered_andReselectOnlyReportsTheExistingKey() {
      val clicks = mutableListOf<TopLevelKey>()
      compose.setContent {
         androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
         ) {
            AppBottomNavigation(
               topLevelKeys = topLevelKeys,
               selectedTopLevel = home,
               onTopLevelSelected = { clicks += it },
            )
         }
      }
      val positions = topLevelKeys.map {
         compose.onNodeWithText(label(it)).fetchSemanticsNode().boundsInRoot.left
      }
      assertEquals(positions.sorted(), positions)
      compose.onNodeWithText(label(home)).performClick()
      compose.waitForIdle()
      assertEquals(listOf(home), clicks)
      compose.onNodeWithText(label(home)).assertIsSelected()
   }

}

/*
 * Didaktik und Lernziele
 *
 * AppBottomNavigation ist zustandslos: Sie zeigt die übergebene Auswahl an und
 * meldet Klicks nur über den Callback. Die Einträge entstehen aus topLevelKeys.
 * Die v2-ComposeRule plant Arbeit über den StandardTestDispatcher ein.
 * onNode-Assertions warten auf Idle. Vor JUnit-Assertions synchronisiert
 * waitForIdle() die ausstehende Compose-Arbeit.
 */
```

## MultiNavDisplayTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplayTest.kt)
Version: AP 8b.2, KDoc- und Kommentarstand auf Basis `31869ef3`; SHA-256: `ae1ec883e62a147357862a84322407a806024e7145b2bff9faf80b2d923e4c0b`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.navigation3.runtime.NavEntry
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MultiNavDisplayTest {
   @get:Rule val compose = createComposeRule()

   @Test fun systemBackRevealsTheStartHistoryBeforePoppingItsVisit() {
      lateinit var state: MultiNavigationState
      lateinit var navigator: MultiNavigator
      compose.setContent {
         state = rememberMultiNavigationState(topLevelKeys = listOf(FirstKey, SecondKey))
         navigator = remember(state) { MultiNavigator(state) }
         MultiNavDisplay(
            navState = state,
            onSystemBack = navigator::onSystemBack,
            animationDuration = 10,
            entryProviderFor = { owner ->
               { key -> NavEntry(key) { Text("$owner:$key") } }
            },
         )
      }
      val visit = DetailKey(id = "start-history")
      compose.runOnIdle {
         assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = visit))
         navigator.selectTab(SecondKey)
      }
      compose.onNodeWithText("$SecondKey:$SecondKey").assertIsDisplayed()
      Espresso.pressBack()
      compose.onNodeWithText("$FirstKey:$visit").assertIsDisplayed()
      compose.runOnIdle {
         assertSame(FirstKey, state.selectedTopLevel)
         assertEquals(listOf(FirstKey, visit), state.backStack)
         assertEquals(listOf(SecondKey), state.stackFor(SecondKey))
      }
      Espresso.pressBack()
      compose.onNodeWithText("$FirstKey:$FirstKey").assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(listOf(FirstKey), state.backStack)
         assertFalse(navigator.onSystemBack())
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Test sendet System Back über Espresso. Am Root Entry des zweiten Tabs
 * wird der erhaltene Detail-Entry im Start-Backstack sichtbar. Erst der nächste
 * Back-Aufruf entfernt diesen Visit. Die Tests in NavigationEntriesTest prüfen
 * getrennt davon den Zustand der Decorators.
 */
```

## MultiNavigationRestorationTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationRestorationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationRestorationTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `a5acb5f203edbdfcb9268c598ccbdaef4865e4a91d8372d3bdf9c232c9d6eac1`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class MultiNavigationRestorationTest {
   @get:Rule val compose = createComposeRule()


   @Test fun factoryRestoresAllThreeHistoriesTheirOwnersAndCrossFeatureVisits() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: MultiNavigationState
      restoration.setContent { state = rememberMultiNavigationState(topLevelKeys = topLevelKeys) }
      val person = DetailKey(id = "person")
      val fromPerson = DetailKey(id = "same-car")
      val fromCars = DetailKey(id = "same-car")
      val drive = DetailKey(id = "drive")
      lateinit var original: MultiNavigationState
      compose.runOnIdle {
         val navigator = MultiNavigator(state)
         assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = person))
         assertTrue(navigator.navigateTo(owner = FirstKey, from = person, destination = fromPerson))
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = fromCars))
         navigator.selectTab(ThirdKey)
         assertTrue(navigator.navigateTo(owner = ThirdKey, from = ThirdKey, destination = drive))
         original = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(ThirdKey, state.selectedTopLevel)
         assertEquals(listOf(FirstKey, person, fromPerson), state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey, fromCars), state.stackFor(SecondKey))
         assertEquals(listOf(ThirdKey, drive), state.backStack)
         assertTrue(state.isActive(owner = ThirdKey, key = drive.copy()))
         val navigator = MultiNavigator(state)
         assertFalse(navigator.navigateBack(owner = FirstKey, from = fromPerson, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         navigator.selectTab(FirstKey)
         assertTrue(navigator.navigateBack(owner = FirstKey, from = fromPerson.copy()))
         assertTrue(state.isActive(owner = FirstKey, key = person.copy()))
         assertEquals(listOf(SecondKey, fromCars), state.stackFor(SecondKey))
         assertEquals(listOf(ThirdKey, drive), state.stackFor(ThirdKey))
      }
   }
   @Test fun factoryRestoresSelectionAndBothHistories_withVisitIdentityAndGuards() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: MultiNavigationState
      restoration.setContent { state = rememberMultiNavigationState(topLevelKeys = listOf(FirstKey, SecondKey)) }
      val newsVisit = DetailKey(id = "https://example.test/news")
      val savedVisit = DetailKey(id = "https://example.test/saved")
      lateinit var original: MultiNavigationState
      compose.runOnIdle {
         val navigator = MultiNavigator(state)
         assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = newsVisit))
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = savedVisit))
         original = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(SecondKey, state.selectedTopLevel)
         assertEquals(listOf(FirstKey, newsVisit), state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey, savedVisit), state.backStack)
         assertTrue(state.isActive(owner = SecondKey, key = savedVisit.copy()))
         val navigator = MultiNavigator(state)
         assertFalse(navigator.navigateBack(owner = FirstKey, from = newsVisit, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertTrue(navigator.navigateBack(owner = SecondKey, from = savedVisit.copy()))
         navigator.selectTab(FirstKey)
         assertTrue(state.isActive(owner = FirstKey, key = newsVisit.copy()))
      }
   }

}

/*
 * Didaktik und Lernziele
 *
 * Die Tests stellen die Tab-Auswahl und zwei beziehungsweise drei Backstacks
 * wieder her. StateRestorationTester prüft dabei den Saveable State.
 * Fachliche IDs, Visits und Owner bleiben auch bei Person -> Fahrzeug erhalten.
 * Den Neustart des gesamten Android-Prozesses deckt der Test nicht ab.
 */
```

## NavigationEntriesTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `ecf3184b0dd140db11daecd1808b35704efb13895c0c73987c49750044e48ba6`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

// Der Test nutzt die produktiven Decorators und NavDisplay mit
// technischen TestKeys.
@RunWith(AndroidJUnit4::class)
class NavigationEntriesTest {
   @get:Rule val compose = createComposeRule()

   private lateinit var state: MultiNavigationState
   private lateinit var navigator: MultiNavigator
   private var entries: List<NavEntry<NavKey>> = emptyList()
   private val provided = mutableSetOf<Pair<TopLevelKey, NavKey>>()
   private val probes = mutableMapOf<Pair<TopLevelKey, NavKey>, Probe>()
   private val composed = mutableSetOf<Pair<TopLevelKey, NavKey>>()

   private class EntryModel : ViewModel() {
      var cleared = false
      override fun onCleared() { cleared = true }
   }

   private data class Probe(
      val model: EntryModel,
      val store: ViewModelStore,
      val counter: MutableIntState,
      val scroll: LazyListState,
      val compositionToken: Any,
   )

   private fun visit(id: String) = DetailKey(id = id)

   private fun show(render: Boolean = true) {
      compose.setContent {
         state = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
         navigator = remember(state) { MultiNavigator(state) }
         val decorated = state.toDecoratedEntries { owner ->
            { key ->
               provided += owner to key
               NavEntry(key, metadata = mapOf("owner" to owner, "key" to key)) {
                  ProbeContent(owner = owner, key = it)
               }
            }
         }
         SideEffect { entries = decorated }
         if (render) NavDisplay(entries = decorated, onBack = { navigator.onSystemBack() })
      }
      compose.waitForIdle()
   }

   @Composable
   private fun ProbeContent(
      owner: TopLevelKey,
      key: NavKey,
   ) {
      val model = viewModel { EntryModel() }
      val store = checkNotNull(LocalViewModelStoreOwner.current).viewModelStore
      val counter = rememberSaveable { mutableIntStateOf(0) }
      val scroll = rememberLazyListState()
      val token = remember { Any() }
      val slot = owner to key
      SideEffect {
         probes[slot] = Probe(
            model = model,
            store = store,
            counter = counter,
            scroll = scroll,
            compositionToken = token,
         )
      }
      DisposableEffect(slot) {
         composed += slot
         onDispose { composed -= slot }
      }
      Column(Modifier.fillMaxSize()) {
         Text("Count: ${counter.intValue}")
         LazyColumn(
            state = scroll,
            modifier = Modifier.weight(1f).testTag(listTag(owner = owner, key = key)),
         ) {
            items(100) { Text("Row $it") }
         }
      }
   }

   private fun listTag(
      owner: TopLevelKey,
      key: NavKey,
   ) = "list:$owner:$key"

   private fun change(action: () -> Unit) {
      compose.runOnIdle(action)
      compose.waitForIdle()
   }

   private fun assertEntries(vararg expected: Pair<TopLevelKey, NavKey>) {
      compose.runOnIdle {
         assertEquals(expected.toList(), entries.map {
            it.metadata.getValue("owner") to it.metadata.getValue("key")
         })
      }
   }

   @Test fun startAndSelectedStackCompositionReactsToPushPopAndTabChanges_withoutMutations() {
      show()
      assertEntries(FirstKey to FirstKey)
      compose.runOnIdle {
         // Der Owner-spezifische Provider wurde bereits vor der Auswahl
         // des zweiten Tabs aufgerufen.
         assertTrue(provided.contains(SecondKey to SecondKey))
         assertEquals(listOf(FirstKey), state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey), state.stackFor(SecondKey))
      }
      val news = visit("news")
      change { assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = news)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news)
      change { navigator.selectTab(SecondKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey)
      val saved = visit("saved")
      change { assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = saved)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey, SecondKey to saved)
      change { assertTrue(navigator.navigateBack(owner = SecondKey, from = saved)) }
      assertEntries(FirstKey to FirstKey, FirstKey to news, SecondKey to SecondKey)
      change { navigator.selectTab(FirstKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to news)
      compose.runOnIdle {
         assertEquals(listOf(FirstKey, news), state.stackFor(FirstKey))
         assertEquals(listOf(SecondKey), state.stackFor(SecondKey))
         assertEquals(PopReason.CANCEL, state.popReason)
      }
   }

   @Test fun equalKeysInDifferentStacksKeepTheProviderOfTheirActualOwner() {
      // Bei identischen Content Keys wird die dekorierte Liste direkt geprüft.
      show(render = false)
      val shared = visit("same")
      change {
         assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = shared))
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = shared.copy()))
      }
      assertEntries(FirstKey to FirstKey, FirstKey to shared, SecondKey to SecondKey, SecondKey to shared)
      change { navigator.selectTab(FirstKey) }
      assertEntries(FirstKey to FirstKey, FirstKey to shared)
      compose.runOnIdle {
         assertFalse(navigator.navigateBack(owner = SecondKey, from = shared))
         assertEquals(listOf(SecondKey, shared), state.stackFor(SecondKey))
      }
   }

   @Test fun hiddenStackRetainsItsViewModelStoreSaveableStateAndScroll_afterRepeatedTabSwitches() {
      show()
      lateinit var home: Probe
      compose.runOnIdle { home = probes.getValue(FirstKey to FirstKey) }
      val saved = visit("saved")
      change {
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = saved))
      }
      change { probes.getValue(SecondKey to saved).counter.intValue = 37 }
      compose.onNodeWithTag(listTag(owner = SecondKey, key = saved)).performScrollToIndex(20)
      lateinit var original: Probe
      compose.runOnIdle {
         original = probes.getValue(SecondKey to saved)
         assertEquals(20, original.scroll.firstVisibleItemIndex)
         assertNotSame(home.model, original.model)
         assertNotSame(home.store, original.store)
      }
      repeat(3) {
         change { navigator.selectTab(FirstKey) }
         compose.runOnIdle {
            assertFalse(composed.contains(SecondKey to saved))
            assertFalse(original.model.cleared)
            assertSame(home.model, probes.getValue(FirstKey to FirstKey).model)
         }
         change { navigator.selectTab(SecondKey) }
         compose.runOnIdle {
            val restored = probes.getValue(SecondKey to saved)
            assertNotSame(original.compositionToken, restored.compositionToken)
            assertSame(original.model, restored.model)
            assertSame(original.store, restored.store)
            assertEquals(37, restored.counter.intValue)
            assertEquals(20, restored.scroll.firstVisibleItemIndex)
            assertEquals(listOf(SecondKey, saved), state.stackFor(SecondKey))
         }
      }
   }

   @Test fun coveredEntryRestoresItsStateAfterPop_andOnlyPoppedViewModelIsCleared() {
      show()
      val first = visit("first")
      val second = visit("second")
      change { assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = first)) }
      change { probes.getValue(FirstKey to first).counter.intValue = 13 }
      compose.onNodeWithTag(listTag(owner = FirstKey, key = first)).performScrollToIndex(12)
      lateinit var previous: Probe
      compose.runOnIdle { previous = probes.getValue(FirstKey to first) }
      change { assertTrue(navigator.navigateTo(owner = FirstKey, from = first, destination = second)) }
      lateinit var popped: Probe
      compose.runOnIdle {
         popped = probes.getValue(FirstKey to second)
         assertNotSame(previous.model, popped.model)
         assertNotSame(previous.store, popped.store)
         assertFalse(previous.model.cleared)
      }
      change { assertTrue(navigator.navigateBack(owner = FirstKey, from = second, reason = PopReason.SAVE)) }
      compose.runOnIdle {
         val restored = probes.getValue(FirstKey to first)
         assertSame(previous.model, restored.model)
         assertEquals(13, restored.counter.intValue)
         assertEquals(12, restored.scroll.firstVisibleItemIndex)
         assertFalse(previous.model.cleared)
         assertTrue(popped.model.cleared)
         assertEquals(PopReason.SAVE, state.popReason)
      }
      val nextVisit = first.copy(entryId = "new-visit")
      change { assertTrue(navigator.navigateBack(owner = FirstKey, from = first)) }
      compose.runOnIdle { assertTrue(previous.model.cleared) }
      change { assertTrue(navigator.navigateTo(owner = FirstKey, from = FirstKey, destination = nextVisit)) }
      compose.runOnIdle {
         val fresh = probes.getValue(FirstKey to nextVisit)
         assertNotSame(previous.model, fresh.model)
         assertEquals(0, fresh.counter.intValue)
         assertEquals(0, fresh.scroll.firstVisibleItemIndex)
      }
   }
   @Test fun thirdHistoryKeepsItsDecoratorsWhileOnlyPeopleAndCarsAreDisplayed() {
      show()
      compose.runOnIdle {
         topLevelKeys.forEach { assertTrue(provided.contains(it to it)) }
      }
      val car = DetailKey(id = "car")
      val drive = DetailKey(id = "drive")
      change {
         navigator.selectTab(SecondKey)
         assertTrue(navigator.navigateTo(owner = SecondKey, from = SecondKey, destination = car))
      }
      change { probes.getValue(SecondKey to car).counter.intValue = 41 }
      compose.onNodeWithTag(listTag(owner = SecondKey, key = car)).performScrollToIndex(20)
      lateinit var carProbe: Probe
      compose.runOnIdle { carProbe = probes.getValue(SecondKey to car) }
      change {
         navigator.selectTab(ThirdKey)
         assertTrue(navigator.navigateTo(owner = ThirdKey, from = ThirdKey, destination = drive))
      }
      change { probes.getValue(ThirdKey to drive).counter.intValue = 73 }
      compose.onNodeWithTag(listTag(owner = ThirdKey, key = drive)).performScrollToIndex(30)
      lateinit var driveProbe: Probe
      compose.runOnIdle {
         driveProbe = probes.getValue(ThirdKey to drive)
         assertNotSame(carProbe.store, driveProbe.store)
      }
      repeat(3) {
         change { navigator.selectTab(FirstKey) }
         assertEntries(FirstKey to FirstKey)
         compose.runOnIdle {
            assertFalse(composed.contains(SecondKey to car))
            assertFalse(composed.contains(ThirdKey to drive))
         }
         change { navigator.selectTab(SecondKey) }
         assertEntries(FirstKey to FirstKey, SecondKey to SecondKey, SecondKey to car)
         compose.runOnIdle {
            val current = probes.getValue(SecondKey to car)
            assertSame(carProbe.store, current.store)
            assertSame(carProbe.model, current.model)
            assertEquals(41, current.counter.intValue)
            assertEquals(20, current.scroll.firstVisibleItemIndex)
            assertFalse(driveProbe.model.cleared)
         }
         change { navigator.selectTab(ThirdKey) }
         assertEntries(FirstKey to FirstKey, ThirdKey to ThirdKey, ThirdKey to drive)
         compose.runOnIdle {
            val current = probes.getValue(ThirdKey to drive)
            assertSame(driveProbe.store, current.store)
            assertSame(driveProbe.model, current.model)
            assertEquals(73, current.counter.intValue)
            assertEquals(30, current.scroll.firstVisibleItemIndex)
            assertFalse(carProbe.model.cleared)
         }
      }
   }

}

/*
 * Didaktik und Lernziele
 *
 * Metadaten des Test-Providers machen Owner und Entry-Reihenfolge sichtbar.
 * Die Tests vergleichen den ViewModelStore, die ViewModel-Instanz,
 * den Saveable State und die Scrollposition eines Visits vor und nach
 * dem Tabwechsel. Ein neuer Composition-Token zeigt, dass die Inhalte neu
 * komponiert wurden. Die Pop-Prüfung beobachtet onCleared. Nach einem neuen
 * Visit beginnen Zähler und Scrollposition wieder bei null. Gleiche Keys
 * in verschiedenen Backstacks werden direkt in der dekorierten Liste geprüft.
 */
```

## SingleNavDisplayTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `c1023dce233d3ebdf2a92d346464c17146739482dbf11a165aea00408e43f45c`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Der Test verwendet den produktiven SingleNavDisplay und seine
// Decorators mit technischen TestKeys.
@RunWith(AndroidJUnit4::class)
class SingleNavDisplayTest {
   @get:Rule val compose = createComposeRule()

   private lateinit var state: SingleNavigationState
   private lateinit var navigator: SingleNavigator
   private val probes = mutableMapOf<NavKey, Probe>()
   private val composed = mutableSetOf<NavKey>()

   private class EntryModel : ViewModel() {
      var cleared = false
      override fun onCleared() { cleared = true }
   }

   private data class Probe(
      val model: EntryModel,
      val store: ViewModelStore,
      val counter: MutableIntState,
      val scroll: LazyListState,
      val compositionToken: Any,
   )


   private fun show() {
      compose.setContent {
         state = rememberSingleNavigationState(startKey = RootKey)
         navigator = remember(state) { SingleNavigator(state) }
         SingleNavDisplay(
            navState = state,
            onSystemBack = navigator::onSystemBack,
            animationDuration = 10,
            entryProvider = { key -> NavEntry(key) { ProbeContent(it) } },
         )
      }
      compose.waitForIdle()
   }

   @Composable
   private fun ProbeContent(key: NavKey) {
      val model = viewModel { EntryModel() }
      val store = checkNotNull(LocalViewModelStoreOwner.current).viewModelStore
      val counter = rememberSaveable { mutableIntStateOf(0) }
      val scroll = rememberLazyListState()
      val token = remember { Any() }
      SideEffect {
         probes[key] = Probe(
            model = model,
            store = store,
            counter = counter,
            scroll = scroll,
            compositionToken = token,
         )
      }
      DisposableEffect(key) {
         composed += key
         onDispose { composed -= key }
      }
      Column(Modifier.fillMaxSize()) {
         Text("Count: ${counter.intValue}")
         LazyColumn(
            state = scroll,
            modifier = Modifier.weight(1f).testTag(listTag(key)),
         ) {
            items(100) { Text("Row $it") }
         }
      }
   }

   private fun listTag(key: NavKey) = "list:$key"

   private fun change(action: () -> Unit) {
      compose.runOnIdle(action)
      compose.waitForIdle()
   }

   @Test fun listKeepsItsViewModelStoreSaveableStateAndScrollAcrossDetailVisits() {
      show()
      change { probes.getValue(RootKey).counter.intValue = 37 }
      compose.onNodeWithTag(listTag(RootKey)).performScrollToIndex(20)
      lateinit var original: Probe
      compose.runOnIdle {
         original = probes.getValue(RootKey)
         assertEquals(20, original.scroll.firstVisibleItemIndex)
      }
      repeat(3) {
         val visit = DetailKey(entityId = "same")
         change {
            assertTrue(navigator.navigateTo(from = RootKey, destination = visit))
         }
         lateinit var detail: Probe
         compose.runOnIdle {
            detail = probes.getValue(visit)
            assertFalse(composed.contains(RootKey))
            assertFalse(original.model.cleared)
            assertNotSame(original.store, detail.store)
         }
         change { assertTrue(navigator.navigateBack(from = visit)) }
         compose.runOnIdle {
            val restored = probes.getValue(RootKey)
            assertNotSame(original.compositionToken, restored.compositionToken)
            assertSame(original.model, restored.model)
            assertSame(original.store, restored.store)
            assertEquals(37, restored.counter.intValue)
            assertEquals(20, restored.scroll.firstVisibleItemIndex)
            assertFalse(original.model.cleared)
            assertTrue(detail.model.cleared)
            assertEquals(listOf(RootKey), state.backStack)
         }
      }
   }

   @Test fun coveredPersonRestoresItsState_andOnlyPoppedVisitsReleaseTheirViewModelStores() {
      show()
      val first = DetailKey(entityId = "same")
      val second = DetailKey(entityId = "same")
      change { assertTrue(navigator.navigateTo(from = RootKey, destination = first)) }
      change { probes.getValue(first).counter.intValue = 13 }
      compose.onNodeWithTag(listTag(first)).performScrollToIndex(12)
      lateinit var covered: Probe
      compose.runOnIdle { covered = probes.getValue(first) }
      change { assertTrue(navigator.navigateTo(from = first, destination = second)) }
      lateinit var popped: Probe
      compose.runOnIdle {
         popped = probes.getValue(second)
         assertFalse(composed.contains(first))
         assertFalse(covered.model.cleared)
         assertNotSame(covered.model, popped.model)
         assertNotSame(covered.store, popped.store)
      }
      change {
         assertTrue(navigator.navigateBack(from = second, reason = PopReason.SAVE))
      }
      compose.runOnIdle {
         val restored = probes.getValue(first)
         assertNotSame(covered.compositionToken, restored.compositionToken)
         assertSame(covered.model, restored.model)
         assertSame(covered.store, restored.store)
         assertEquals(13, restored.counter.intValue)
         assertEquals(12, restored.scroll.firstVisibleItemIndex)
         assertFalse(covered.model.cleared)
         assertTrue(popped.model.cleared)
         assertEquals(PopReason.SAVE, state.popReason)
         assertEquals(listOf(RootKey, first), state.backStack)
      }
      change { assertTrue(navigator.navigateBack(from = first)) }
      compose.runOnIdle { assertTrue(covered.model.cleared) }
      val next = DetailKey(entityId = "same")
      change { assertTrue(navigator.navigateTo(from = RootKey, destination = next)) }
      compose.runOnIdle {
         val fresh = probes.getValue(next)
         assertNotEquals(first.entryId, next.entryId)
         assertNotSame(covered.model, fresh.model)
         assertNotSame(covered.store, fresh.store)
         assertEquals(0, fresh.counter.intValue)
         assertEquals(0, fresh.scroll.firstVisibleItemIndex)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Tests verwenden SingleNavDisplay samt produktiver Decorators. Verlässt
 * ein verdeckter Entry die Composition, behält er seinen ViewModelStore
 * und Saveable State einschließlich der Scrollposition. Pop gibt den Store
 * frei. Ein neuer Visit für dieselbe fachliche ID erhält ein neues ViewModel.
 */
```

## SingleNavigationRestorationTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationRestorationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationRestorationTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `5a5328dbf5a62ea64184e6cdddc71d16f8153202eb08e8de366d2dab8c36cc26`.
Lernziel: Technische Guards, Serialisierung, Restoration, Decorators und Lebensdauer ohne fachliche Persistenz prüfen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SingleNavigationRestorationTest {
   @get:Rule val compose = createComposeRule()

   @Test fun factoryUsesTheProvidedStartKey_andRetainsIdentityAcrossRecomposition() {
      val start = DetailKey(entityId = "configured-root")
      val recomposition = mutableIntStateOf(0)
      lateinit var state: SingleNavigationState
      compose.setContent {
         state = rememberSingleNavigationState(startKey = start)
         Text("${recomposition.intValue}: ${state.backStack.last()}")
      }
      lateinit var original: SingleNavigationState
      compose.runOnIdle {
         original = state
         assertEquals(listOf(start), state.backStack)
         assertTrue(state.isActive(start))
         recomposition.intValue++
      }
      compose.runOnIdle {
         assertSame(original, state)
         assertEquals(listOf(start), state.backStack)
      }
   }

   @Test fun productionFactoryRestoresThePeopleRoot() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: SingleNavigationState
      restoration.setContent {
         state = rememberSingleNavigationState(startKey = RootKey)
         Text(state.backStack.last().toString())
      }
      lateinit var before: SingleNavigationState
      compose.runOnIdle {
         before = state
         assertEquals(listOf(RootKey), state.backStack)
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(before, state)
         assertEquals(listOf(RootKey), state.backStack)
         assertTrue(state.isActive(RootKey))
         assertEquals(PopReason.CANCEL, state.popReason)
      }
   }

   @Test fun productionFactoryRestoresEveryVisitIdentity_andRejectsOldOrCoveredCallbacks() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: SingleNavigationState
      lateinit var navigator: SingleNavigator
      restoration.setContent {
         state = rememberSingleNavigationState(startKey = RootKey)
         navigator = remember(state) { SingleNavigator(state) }
         Text(state.backStack.last().toString())
      }
      val old = DetailKey(entityId = "same")
      val covered = DetailKey(entityId = "same")
      val current = DetailKey(entityId = "same")
      lateinit var before: SingleNavigationState
      compose.runOnIdle {
         assertTrue(navigator.navigateTo(from = RootKey, destination = old))
         assertTrue(navigator.navigateBack(from = old, reason = PopReason.SAVE))
         assertTrue(navigator.navigateTo(from = RootKey, destination = covered))
         assertTrue(navigator.navigateTo(from = covered, destination = current))
         assertEquals(PopReason.SAVE, state.popReason)
         before = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(before, state)
         assertEquals(listOf(RootKey, covered, current), state.backStack)
         assertNotSame(covered, state.backStack[1])
         assertNotSame(current, state.backStack[2])
         assertEquals(covered.entryId, (state.backStack[1] as DetailKey).entryId)
         assertEquals(current.entryId, (state.backStack[2] as DetailKey).entryId)
         assertFalse(state.isActive(RootKey))
         assertFalse(state.isActive(covered))
         assertTrue(state.isActive(current))
         // PopReason startet nach der Wiederherstellung mit CANCEL,
         // da er nicht im Backstack gespeichert wird.
         assertEquals(PopReason.CANCEL, state.popReason)
         assertFalse(navigator.navigateBack(from = old, reason = PopReason.SAVE))
         assertFalse(navigator.navigateBack(from = covered, reason = PopReason.SAVE))
         assertFalse(navigator.navigateTo(from = old, destination = DetailKey()))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertEquals(listOf(RootKey, covered, current), state.backStack)
         assertTrue(navigator.navigateBack(from = current.copy(), reason = PopReason.SAVE))
         assertEquals(listOf(RootKey, covered), state.backStack)
         assertTrue(state.isActive(covered))
         assertEquals(PopReason.SAVE, state.popReason)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * StateRestorationTester sichert den Zustand
 * der Factory mit rememberNavBackStack und stellt ihn wieder her.
 * Anschließend prüft der Test die Visit-Identität und die Guards. Er simuliert
 * die Wiederherstellung von Saveable State innerhalb des laufenden Prozesses.
 */
```

Die Fixture-Quellen [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt) und [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt) sind byteidentisch. Sie liegen absichtlich in getrennten Test-Source-Sets; die folgende vollständige Kopie gilt für beide.

## SingleTestKeys

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `30857f7b3f331e7b739e89d1cc6cde0be32b2fa81b2dfd5e7798d089668b827a`.
Lernziel: Technische serialisierbare Keys mit getrennter Fach-/Visit-Identität definieren.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import androidx.navigation3.runtime.NavKey
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal data object RootKey : NavKey

@Serializable
internal data class DetailKey(
   val entityId: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * Technische TestKeys trennen fachliche Identität und serialisierte
 * Besuchsidentität. Shared benötigt keine Keys einer konkreten Anwendung.
 */
```

Die Fixture-Quellen [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt) und [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt) sind byteidentisch. Sie liegen absichtlich in getrennten Test-Source-Sets; die folgende vollständige Kopie gilt für beide.

## MultiTestKeys

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt)
Version: AP 7b.4, geprüfter Arbeitsstand auf Basis 61f1feb3; SHA-256: `99f89bd4a9fbf3547d879105dd9612ca2351b587fd232b1a72d924225ec43d4d`.
Lernziel: Technische serialisierbare Keys mit getrennter Fach-/Visit-Identität definieren.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.navigation3.runtime.NavKey
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal data object FirstKey : TopLevelKey {
   override val icon get() = Icons.Default.Home
   override val labelRes get() = android.R.string.ok
}

@Serializable
internal data object SecondKey : TopLevelKey {
   override val icon get() = Icons.Default.Star
   override val labelRes get() = android.R.string.cancel
}

@Serializable
internal data object ThirdKey : TopLevelKey {
   override val icon get() = Icons.Default.Info
   override val labelRes get() = android.R.string.copy
}

@Serializable
internal data class DetailKey(
   val id: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

internal val topLevelKeys: List<TopLevelKey> = listOf(FirstKey, SecondKey, ThirdKey)

/*
 * Didaktik und Lernziele
 *
 * Technische Keys besitzen keine fachlichen Daten oder App-Ressourcen.
 * Zwei beziehungsweise drei Wurzeln und unabhängige Besuchsidentitäten
 * erlauben Navigationstests ohne Persistenz, Paging oder Feature-ViewModels.
 */
```

## Anwendungsspezifische Restoration

Die öffentlichen Factories werden in jedem App-Modul zusätzlich mit dessen tatsächlichen serialisierbaren Keys geprüft. Diese Fälle sind Saveable-State-Restore, kein vollständiger Process-Death-Nachweis.

## Restoration: A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `8125257cdab09ee9f3a3a1c3317b3ca358a1dd88c5ffb3814d556208643257c5`.
Lernziel: Konkrete App-Key-Serializer, Besuchsidentität und Guards über die Shared-Modulgrenze prüfen.

```kotlin
package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigationState
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationRestorationTest {
   @get:Rule val compose = createComposeRule()

   @Test fun productionFactoryRestoresThePeopleRoot() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: SingleNavigationState
      restoration.setContent {
         state = rememberSingleNavigationState(startKey = PeopleKey)
         Text(state.backStack.last().toString())
      }
      lateinit var before: SingleNavigationState
      compose.runOnIdle {
         before = state
         assertEquals(listOf(PeopleKey), state.backStack)
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(before, state)
         assertEquals(listOf(PeopleKey), state.backStack)
         assertTrue(state.isActive(PeopleKey))
         assertEquals(PopReason.CANCEL, state.popReason)
      }
   }

   @Test fun productionFactoryRestoresEveryVisitIdentity_andRejectsOldOrCoveredCallbacks() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: SingleNavigationState
      lateinit var navigator: SingleNavigator
      restoration.setContent {
         state = rememberSingleNavigationState(startKey = PeopleKey)
         navigator = remember(state) { SingleNavigator(state) }
         Text(state.backStack.last().toString())
      }
      val old = PersonKey(personId = "same")
      val covered = PersonKey(personId = "same")
      val current = PersonKey(personId = "same")
      lateinit var before: SingleNavigationState
      compose.runOnIdle {
         assertTrue(navigator.navigateTo(from = PeopleKey, destination = old))
         assertTrue(navigator.navigateBack(from = old, reason = PopReason.SAVE))
         assertTrue(navigator.navigateTo(from = PeopleKey, destination = covered))
         assertTrue(navigator.navigateTo(from = covered, destination = current))
         assertEquals(PopReason.SAVE, state.popReason)
         before = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(before, state)
         assertEquals(listOf(PeopleKey, covered, current), state.backStack)
         assertNotSame(covered, state.backStack[1])
         assertNotSame(current, state.backStack[2])
         assertEquals(covered.entryId, (state.backStack[1] as PersonKey).entryId)
         assertEquals(current.entryId, (state.backStack[2] as PersonKey).entryId)
         assertFalse(state.isActive(PeopleKey))
         assertFalse(state.isActive(covered))
         assertTrue(state.isActive(current))
         // Nach State Restoration beginnt PopReason wieder mit CANCEL.
         assertEquals(PopReason.CANCEL, state.popReason)
         assertFalse(navigator.navigateBack(from = old, reason = PopReason.SAVE))
         assertFalse(navigator.navigateBack(from = covered, reason = PopReason.SAVE))
         assertFalse(navigator.navigateTo(from = old, destination = PersonKey()))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertEquals(listOf(PeopleKey, covered, current), state.backStack)
         assertTrue(navigator.navigateBack(from = current.copy(), reason = PopReason.SAVE))
         assertEquals(listOf(PeopleKey, covered), state.backStack)
         assertTrue(state.isActive(covered))
         assertEquals(PopReason.SAVE, state.popReason)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * StateRestorationTester speichert und rekonstruiert den Zustand
 * der tatsächlichen Factory mit rememberNavBackStack.
 * Der Test übergibt keine vorrestaurierte Liste an einen Konstruktor.
 * Er prüft Besuchsidentität und Guards nach Wiederherstellung. Dies ist
 * Saveable-State-Restore, kein vollständiger Android-Process-Death-Test.
 */
```

## Restoration: A5_02_UsedCarsRoom3

Projekt: A5_02_UsedCarsRoom3
Pfad: [A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `13165941d2625e4ec8c3133e86a850128014db59aaec7d057a4d5d096da3469e`.
Lernziel: Konkrete App-Key-Serializer, Besuchsidentität und Guards über die Shared-Modulgrenze prüfen.

```kotlin
package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberNavKey
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class NavigationRestorationTest {
   @get:Rule val compose = createComposeRule()


   @Test fun selectedPeopleKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = TDrivesKey, selected = PeopleKey)
   }

   @Test fun selectedCarsKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = PeopleKey, selected = CarsKey)
   }

   @Test fun selectedTestDrivesKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = CarsKey, selected = TDrivesKey)
   }

   private fun assertSelectionRestores(
      initial: TopLevelKey,
      selected: TopLevelKey,
   ) {
      val restoration = StateRestorationTester(compose)
      lateinit var selection: MutableState<TopLevelKey>
      restoration.setContent { selection = rememberNavKey(initialKey = initial, topLevelKeys = topLevelKeys) }
      compose.runOnIdle {
         assertSame(initial, selection.value)
         selection.value = selected
      }
      lateinit var original: MutableState<TopLevelKey>
      compose.runOnIdle { original = selection }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, selection)
         assertSame(selected, selection.value)
      }
   }

   @Test fun factoryRestoresAllThreeHistoriesTheirOwnersAndCrossFeatureVisits() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: MultiNavigationState
      restoration.setContent { state = rememberMultiNavigationState(topLevelKeys = topLevelKeys) }
      val person = PersonKey(personId = "person")
      val fromPerson = CarKey(carId = "same-car")
      val fromCars = CarKey(carId = "same-car")
      val drive = TDriveKey(tDriveId = "drive")
      lateinit var original: MultiNavigationState
      compose.runOnIdle {
         val navigator = MultiNavigator(state)
         assertTrue(navigator.navigateTo(owner = PeopleKey, from = PeopleKey, destination = person))
         assertTrue(navigator.navigateTo(owner = PeopleKey, from = person, destination = fromPerson))
         navigator.selectTab(CarsKey)
         assertTrue(navigator.navigateTo(owner = CarsKey, from = CarsKey, destination = fromCars))
         navigator.selectTab(TDrivesKey)
         assertTrue(navigator.navigateTo(owner = TDrivesKey, from = TDrivesKey, destination = drive))
         original = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(TDrivesKey, state.selectedTopLevel)
         assertEquals(listOf(PeopleKey, person, fromPerson), state.stackFor(PeopleKey))
         assertEquals(listOf(CarsKey, fromCars), state.stackFor(CarsKey))
         assertEquals(listOf(TDrivesKey, drive), state.backStack)
         assertTrue(state.isActive(owner = TDrivesKey, key = drive.copy()))
         val navigator = MultiNavigator(state)
         assertFalse(navigator.navigateBack(owner = PeopleKey, from = fromPerson, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         navigator.selectTab(PeopleKey)
         assertTrue(navigator.navigateBack(owner = PeopleKey, from = fromPerson.copy()))
         assertTrue(state.isActive(owner = PeopleKey, key = person.copy()))
         assertEquals(listOf(CarsKey, fromCars), state.stackFor(CarsKey))
         assertEquals(listOf(TDrivesKey, drive), state.stackFor(TDrivesKey))
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Alle drei Bereichs-Keys werden mit dem produktiven Serializer gespeichert.
 * StateRestorationTester erzeugt neue Auswahl- und Stack-Instanzen.
 * Fachliche IDs, Visit-Identität und Owner-Zuordnung bleiben einschließlich
 * Person -> Fahrzeug erhalten. Dies ist ein Saveable-State-Restore,
 * kein vollständiger Prozesstod.
 */
```

## Restoration: A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 8b.4c, Kommentarbreite der Live-Lehre. SHA-256: `7a1e6a883a3542af65eca4ab3c2bc17cee503cae8db17ce486096dc839d6e30e`.
Lernziel: Konkrete App-Key-Serializer, Besuchsidentität und Guards über die Shared-Modulgrenze prüfen.

```kotlin
package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigationState
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationRestorationTest {
   @get:Rule val compose = createComposeRule()

   @Test fun productionFactoryRestoresThePeopleRoot() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: SingleNavigationState
      restoration.setContent {
         state = rememberSingleNavigationState(startKey = PeopleKey)
         Text(state.backStack.last().toString())
      }
      lateinit var before: SingleNavigationState
      compose.runOnIdle {
         before = state
         assertEquals(listOf(PeopleKey), state.backStack)
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(before, state)
         assertEquals(listOf(PeopleKey), state.backStack)
         assertTrue(state.isActive(PeopleKey))
         assertEquals(PopReason.CANCEL, state.popReason)
      }
   }

   @Test fun productionFactoryRestoresEveryVisitIdentity_andRejectsOldOrCoveredCallbacks() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: SingleNavigationState
      lateinit var navigator: SingleNavigator
      restoration.setContent {
         state = rememberSingleNavigationState(startKey = PeopleKey)
         navigator = remember(state) { SingleNavigator(state) }
         Text(state.backStack.last().toString())
      }
      val old = PersonKey(personId = "same")
      val covered = PersonKey(personId = "same")
      val current = PersonKey(personId = "same")
      lateinit var before: SingleNavigationState
      compose.runOnIdle {
         assertTrue(navigator.navigateTo(from = PeopleKey, destination = old))
         assertTrue(navigator.navigateBack(from = old, reason = PopReason.SAVE))
         assertTrue(navigator.navigateTo(from = PeopleKey, destination = covered))
         assertTrue(navigator.navigateTo(from = covered, destination = current))
         assertEquals(PopReason.SAVE, state.popReason)
         before = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(before, state)
         assertEquals(listOf(PeopleKey, covered, current), state.backStack)
         assertNotSame(covered, state.backStack[1])
         assertNotSame(current, state.backStack[2])
         assertEquals(covered.entryId, (state.backStack[1] as PersonKey).entryId)
         assertEquals(current.entryId, (state.backStack[2] as PersonKey).entryId)
         assertFalse(state.isActive(PeopleKey))
         assertFalse(state.isActive(covered))
         assertTrue(state.isActive(current))
         // Nach State Restoration beginnt PopReason wieder mit CANCEL.
         assertEquals(PopReason.CANCEL, state.popReason)
         assertFalse(navigator.navigateBack(from = old, reason = PopReason.SAVE))
         assertFalse(navigator.navigateBack(from = covered, reason = PopReason.SAVE))
         assertFalse(navigator.navigateTo(from = old, destination = PersonKey()))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertEquals(listOf(PeopleKey, covered, current), state.backStack)
         assertTrue(navigator.navigateBack(from = current.copy(), reason = PopReason.SAVE))
         assertEquals(listOf(PeopleKey, covered), state.backStack)
         assertTrue(state.isActive(covered))
         assertEquals(PopReason.SAVE, state.popReason)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * StateRestorationTester speichert und rekonstruiert den Zustand
 * der tatsächlichen Factory mit rememberNavBackStack.
 * Der Test übergibt keine bereits rekonstruierte Liste an einen Konstruktor.
 * Er prüft Visit-Identität und Guards nach Wiederherstellung.
 * Die Prüfung betrifft Saveable State innerhalb desselben Prozesses.
 */
```

## Restoration: A5_11_NewsApiRetrofit

Projekt: A5_11_NewsApiRetrofit
Pfad: [A5_11_NewsApiRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_11_NewsApiRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 8b.4d/e, Kommentar- und Kotlin-Formatierung. SHA-256: `41b384d47dac13835a7be8b62f59a5e33ca72e23abe066d1ec17afb8fed2f10b`.
Lernziel: Konkrete App-Key-Serializer, Besuchsidentität und Guards über die Shared-Modulgrenze prüfen.

```kotlin
package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberNavKey
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import de.rogallab.mobile.domain.entities.Article
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class NavigationRestorationTest {
   @get:Rule val compose = createComposeRule()


   @Test fun selectedArticlesKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = NewsKey, selected = ArticlesKey)
   }

   @Test fun selectedNewsKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = ArticlesKey, selected = NewsKey)
   }

   private fun assertSelectionRestores(
      initial: TopLevelKey,
      selected: TopLevelKey,
   ) {
      val restoration = StateRestorationTester(compose)
      lateinit var selection: MutableState<TopLevelKey>
      restoration.setContent { selection = rememberNavKey(initialKey = initial, topLevelKeys = topLevelKeys) }
      compose.runOnIdle {
         assertSame(initial, selection.value)
         selection.value = selected
      }
      lateinit var original: MutableState<TopLevelKey>
      compose.runOnIdle { original = selection }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, selection)
         assertSame(selected, selection.value)
      }
   }

   @Test fun factoryRestoresSelectionAndBothHistories_withVisitIdentityAndGuards() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: MultiNavigationState
      restoration.setContent { state = rememberMultiNavigationState(topLevelKeys = topLevelKeys) }
      val newsVisit = ArticleKey(article = Article(url = "https://example.test/news"), allowSave = true)
      val savedVisit = ArticleKey(article = Article(url = "https://example.test/saved"), allowSave = false)
      lateinit var original: MultiNavigationState
      compose.runOnIdle {
         val navigator = MultiNavigator(state)
         assertTrue(navigator.navigateTo(owner = NewsKey, from = NewsKey, destination = newsVisit))
         navigator.selectTab(ArticlesKey)
         assertTrue(navigator.navigateTo(owner = ArticlesKey, from = ArticlesKey, destination = savedVisit))
         original = state
      }
      // Die Factory baut den Zustand neu auf. Die Assertions vergleichen
      // Auswahl und NavKeys, keine ViewModel-Instanzen.
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(ArticlesKey, state.selectedTopLevel)
         assertEquals(listOf(NewsKey, newsVisit), state.stackFor(NewsKey))
         assertEquals(listOf(ArticlesKey, savedVisit), state.backStack)
         assertTrue(state.isActive(owner = ArticlesKey, key = savedVisit.copy()))
         val navigator = MultiNavigator(state)
         assertFalse(navigator.navigateBack(owner = NewsKey, from = newsVisit, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertTrue(navigator.navigateBack(owner = ArticlesKey, from = savedVisit.copy()))
         navigator.selectTab(NewsKey)
         assertTrue(state.isActive(owner = NewsKey, key = newsVisit.copy()))
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Wiederherstellung läuft über die Saveable-State-Registrierung
 * der Factory. StateRestorationTester sichert den Saveable State,
 * entfernt die Komposition und stellt sie mit neuen State-Instanzen wieder her,
 * einschließlich beider Stacks. Der Test rekonstruiert Saveable State
 * innerhalb desselben Prozesses. Visit-Identität und Owner-Guards gelten
 * auch nach Wiederherstellung.
 */
```

## Restoration: A5_12_NewsApiPagingRetrofit

Projekt: A5_12_NewsApiPagingRetrofit
Pfad: [A5_12_NewsApiPagingRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_12_NewsApiPagingRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 7b.4, geprüfter Arbeitsstand auf Basis 61f1feb3; SHA-256: `1118a21e4344ccf5fcb2907f129a75dd1d5999e6cbf0a155a467358c6c9993e7`.
Lernziel: Konkrete App-Key-Serializer, Besuchsidentität und Guards über die Shared-Modulgrenze prüfen.

```kotlin
package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberNavKey
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import de.rogallab.mobile.domain.entities.Article
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class NavigationRestorationTest {
   @get:Rule val compose = createComposeRule()


   @Test fun selectedArticlesKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = NewsKey, selected = ArticlesKey)
   }

   @Test fun selectedNewsKeySurvivesActualSaveableStateRestore() {
      assertSelectionRestores(initial = ArticlesKey, selected = NewsKey)
   }

   private fun assertSelectionRestores(
      initial: TopLevelKey,
      selected: TopLevelKey,
   ) {
      val restoration = StateRestorationTester(compose)
      lateinit var selection: MutableState<TopLevelKey>
      restoration.setContent { selection = rememberNavKey(initialKey = initial, topLevelKeys = topLevelKeys) }
      compose.runOnIdle {
         assertSame(initial, selection.value)
         selection.value = selected
      }
      lateinit var original: MutableState<TopLevelKey>
      compose.runOnIdle { original = selection }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, selection)
         assertSame(selected, selection.value)
      }
   }

   @Test fun factoryRestoresSelectionAndBothHistories_withVisitIdentityAndGuards() {
      val restoration = StateRestorationTester(compose)
      lateinit var state: MultiNavigationState
      restoration.setContent { state = rememberMultiNavigationState(topLevelKeys = topLevelKeys) }
      val newsVisit = ArticleKey(article = Article(url = "https://example.test/news"), allowSave = true)
      val savedVisit = ArticleKey(article = Article(url = "https://example.test/saved"), allowSave = false)
      lateinit var original: MultiNavigationState
      compose.runOnIdle {
         val navigator = MultiNavigator(state)
         assertTrue(navigator.navigateTo(owner = NewsKey, from = NewsKey, destination = newsVisit))
         navigator.selectTab(ArticlesKey)
         assertTrue(navigator.navigateTo(owner = ArticlesKey, from = ArticlesKey, destination = savedVisit))
         original = state
      }
      restoration.emulateSavedInstanceStateRestore()
      compose.runOnIdle {
         assertNotSame(original, state)
         assertSame(ArticlesKey, state.selectedTopLevel)
         assertEquals(listOf(NewsKey, newsVisit), state.stackFor(NewsKey))
         assertEquals(listOf(ArticlesKey, savedVisit), state.backStack)
         assertTrue(state.isActive(owner = ArticlesKey, key = savedVisit.copy()))
         val navigator = MultiNavigator(state)
         assertFalse(navigator.navigateBack(owner = NewsKey, from = newsVisit, reason = PopReason.SAVE))
         assertEquals(PopReason.CANCEL, state.popReason)
         assertTrue(navigator.navigateBack(owner = ArticlesKey, from = savedVisit.copy()))
         navigator.selectTab(NewsKey)
         assertTrue(state.isActive(owner = NewsKey, key = newsVisit.copy()))
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Serialisierungstests prüfen das tatsächlich verwendete NavKeySerializer-Format.
 * StateRestorationTester sichert den Saveable State, entfernt die Komposition und
 * stellt sie mit neuen State-Instanzen wieder her, einschließlich beider Stacks.
 * Das ist mehr als ein Konstruktor-Test, aber kein echter Android-Prozesstod.
 * Besuchsidentität und Besitzer-Guards gelten auch nach Wiederherstellung.
 */
```
