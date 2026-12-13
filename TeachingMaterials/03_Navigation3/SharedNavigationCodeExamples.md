# Shared Navigation – vollständige aktuelle Quellcodebeispiele

Sprachstand AP 8b: Deutsche Kommentare, unveränderte Nicht-Kommentar-Tokens; Basis `088ff8ed`, noch nicht committed. Die folgenden vollständigen Beispiele und SHA-256-Werte entsprechen den aktuellen Quelldateien. Historische Testergebnisse bleiben in ihren jeweiligen Prüfberichten erhalten. [Sprachprüfung](../10_Testing/LanguageConsolidationValidation_ger.md).

Die technische Shared-Architektur entspricht AP 7b.4. Die folgenden Beispiele sind vollständige Kopien tatsächlicher Produktions- und Testdateien mit dem Sprachstand AP 8b. Es gibt keine parallelen Entwurfsimplementierungen. Maßgeblich bleiben die verlinkten Quellen. Historische technische Abnahme: [Validation7b4](SharedNavigationValidation7b4.md).

## BackStackOperations.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `711979d7d3671b0b2f37270965425e9653282b4e4874b95f54dc568d90f1231f`. Noch nicht committed.
Lernziel: Interne Push-/Pop-Helfer, Root-Schutz und Logging ohne Fachlogik.

```kotlin
package de.rogallab.mobile.shared.ui.navigation

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.domain.utilities.Alog

private const val TAG = "<-AppNavigation"

// Einen Key als aktuelle Destination anhängen; der EntryProvider erzeugt ihre UI.
internal fun add(
   destination: NavKey,
   backStack: MutableList<NavKey>,
) {
   // Der Backstack speichert Destinations-Keys statt Screens oder Domain-Objekte.
   backStack.add(destination)

   logNavigationOperation("add", destination, backStack)
}

// Die aktuelle Destination entfernen und die Root-Destination erhalten.
internal fun remove(
   backStack: MutableList<NavKey>,
) {
   if (backStack.size > 1) {
      // Die Rückkehr zum vorherigen Key darf niemals die Root-Destination entfernen.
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

// Eine Navigationsoperation und den vollständigen aktuellen Backstack protokollieren.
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
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `fe4501f4bdbf6a9b6fed1cd371ad8812f7441cbd22f62e8fb4622a75f38cd168`. Noch nicht committed.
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

// NavDisplay-Transitions anhand von Richtung und abgeschlossener Aktion wählen.
// Die Animationswahl führt niemals Save, Cancel oder eine Backstack-Mutation aus.
class NavigationAnimations(private val animationDuration: Int) {

   // Vorwärtsnavigation:
   // - Der neue Screen kommt von rechts herein.
   // - Der aktuelle Screen geht nach links hinaus.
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

   // Rücknavigation verwendet unterschiedliche Animationen für Save und Cancel.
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

   // Predictive Back macht die Geste durch Skalierung und Überblendung sichtbar.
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
 * - Vorwärts- und Rückwärtsnavigation erhalten bewusst unterschiedliche
 *   Animationen. Dadurch ist die Richtung einer Navigation sofort sichtbar.
 *
 * - Auch Save und Cancel unterscheiden sich beim Zurücknavigieren:
 *   Save verwendet die klassische horizontale Rückwärtsanimation, Cancel
 *   blendet den vorherigen Screen ein und lässt den aktuellen nach unten
 *   verschwinden.
 *
 * - Predictive Back besitzt eine eigene Scale-/Fade-Animation.
 *
 * Lernziele:
 *
 * - Navigationsrichtung über Animationen sichtbar machen.
 * - transitionSpec, popTransitionSpec und predictivePopTransitionSpec
 *   unterscheiden.
 */
```

## PopReason.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `d9484a8d023a378408c89dc29f51f4eb83dacc5bc7e733c60fde82835c08512e`. Noch nicht committed.
Lernziel: Den Darstellungsgrund von der fachlichen Operation unterscheiden.

```kotlin
package de.rogallab.mobile.shared.ui.navigation

// Eine Pop-Animation wählen; dieser Wert führt weder Save noch Cancel aus.
enum class PopReason {
   SAVE,
   CANCEL,
}

/*
 * Didaktik und Lernziele
 *
 * PopReason beschreibt die Rückwärtsanimation nach fachlichem Closing.
 * SAVE und CANCEL führen selbst keine fachlichen Operationen aus.
 */
```

## single/SingleNavigationState.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `c7a185cb0a06c2e1b33365ed0459a5d81959d90a884d6af3baeabfe1346c8dd0`. Noch nicht committed.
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

// Hold navigation data; SingleNavigator applies navigation operations.
@Stable
class SingleNavigationState internal constructor(
   internal val mutableBackStack: MutableList<NavKey>,
) {
   // Snapshot-Lesezugriffe reaktiv halten und Mutation über die UI-API verhindern.
   val backStack: List<NavKey> =
      Collections.unmodifiableList(mutableBackStack)

   var popReason by mutableStateOf(PopReason.CANCEL)
      internal set

   // Wiederhergestellte gleiche Keys identifizieren denselben serialisierten Besuch.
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

/*
 * Didaktik und Lernziele
 *
 * SingleNavigationState besitzt einen gespeicherten Backstack und den PopReason.
 * Die öffentliche Ansicht ist unveränderbar und bleibt reaktiv.
 * SingleNavigator prüft Navigationswünsche und verändert den Zustand.
 * Eine Bereichsauswahl und Besitzer-Zuordnung werden hier nicht benötigt.
 */
```

## single/SingleNavigator.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `7a3a8496d5bd77c88e822985502f6d690084173c12fd4408f854576221198b44`. Noch nicht committed.
Lernziel: Aktive Visit-Guards, Root-Schutz und unveränderter Root-PopReason.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.add
import de.rogallab.mobile.shared.ui.navigation.remove
import de.rogallab.mobile.shared.ui.navigation.logNavigationOperation

// Navigationsregeln anwenden, ohne fachliche Aktionen auszuführen.
class SingleNavigator(
   private val navigationState: SingleNavigationState,
) {
   fun navigateTo(
      from: NavKey,
      destination: NavKey,
   ): Boolean {
      // Callbacks verdeckter, entfernter oder abgelöster Besuche ignorieren.
      if (!navigationState.isActive(from)) return false

      add(
         destination = destination,
         backStack = navigationState.mutableBackStack,
      )
      return true
   }

   fun navigateBack(
      from: NavKey,
      reason: PopReason = PopReason.CANCEL,
   ): Boolean {
      val stack = navigationState.mutableBackStack

      // Nur der aktive Besuch darf sich schließen; den Root Entry erhalten.
      if (!navigationState.isActive(from) || stack.size <= 1) {
         return false
      }

      // Den Darstellungsgrund erst nach Annahme des Pops setzen.
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   fun onSystemBack(): Boolean {
      val from = navigationState.backStack.lastOrNull() ?: return false

      // Am Root Entry liefert navigateBack false, ohne den State zu ändern.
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
 * Nur der aktuelle Besuch darf Navigation auslösen.
 * BackStackOperations erhält Root-Schutz und Logging.
 * SAVE und CANCEL beschreiben die Darstellung nach fachlichem Closing.
 * System Back liefert an der Wurzel false, ohne Stack oder PopReason zu ändern.
 * Fachliche Aktionen bleiben beim Feature und werden hier nicht ausgeführt.
 */
```

## single/SingleNavDisplay.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `e2bd8b93b4a181e2f4febb4151850d21ebcadec97e2fdb02ffc6b5bd36be955b`. Noch nicht committed.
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

   // Beide Decorators an einem dauerhaften Composition-Ort halten.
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
 * SingleNavDisplay dekoriert und zeigt genau einen Backstack.
 * SaveableState und ViewModelStores gehören zu den Navigationseinträgen.
 * Der SingleNavigator verarbeitet Back; Transitionen verändern keine Fachzustände.
 * Die unveränderbare Stack-Ansicht benötigt einen ausdrücklichen Back-Callback.
 * An der Root-Szene kann Androids reguläre Activity-Back-Verarbeitung greifen;
 * der interne NavDisplay-Back-Handler benötigt eine Vorgängerszene.
 */
```

## multiple/MultiNavigationState.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `50a4135a562fc03480542101737a0ee0551d419009bf7c9f0381071755632662`. Noch nicht committed.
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

// Statische Konfiguration, NavigationState und reaktive Abfragen halten.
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

   fun stackFor(key: TopLevelKey): List<NavKey> = stackViews.getValue(key)

   // Gewählter Owner und vollständige Visit-Identität müssen zum Abfragezeitpunkt übereinstimmen.
   fun isActive(
      owner: TopLevelKey,
      key: NavKey,
   ): Boolean =
      selectedTopLevel == owner && stackFor(owner).lastOrNull() == key
}

// Konfiguration und Reihenfolge bleiben während der Lebensdauer dieser Composition statisch.
@Composable
fun rememberMultiNavigationState(
   topLevelKeys: List<TopLevelKey>,
): MultiNavigationState {
   require(topLevelKeys.isNotEmpty()) { "Configure at least one top-level destination." }
   require(topLevelKeys.distinct().size == topLevelKeys.size) { "Top-level keys must be distinct." }
   val configuredKeys = remember { topLevelKeys.toList() }
   require(configuredKeys == topLevelKeys) { "Top-level configuration must remain static." }

   // Jede Backstack-Factory während der Composition in fester Reihenfolge aufrufen.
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
 * Die Anwendung liefert eine statische, geordnete Liste konkreter Root-Keys.
 * Die erste Wurzel ist die Startdestination; Auswahl und Historien sind getrennt.
 * Die öffentliche Konfiguration und Stack-Ansichten sind unveränderbar.
 * Snapshot-Lesezugriffe bleiben reaktiv; Mutationen und Setter bleiben internal.
 * rememberNavBackStack speichert jede Historie, rememberNavKey die Auswahl.
 * Serialisierbare Keys bleiben in der Anwendung; fachliche Daten gehören nicht hierher.
 * NavigationEntries dekoriert alle Historien, MultiNavigator führt Operationen aus.
 */
```

## multiple/MultiNavigator.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `2f5e3ca5b9114c035f669563254b4f0785ef466da73aca2dc946c7ac3745000a`. Noch nicht committed.
Lernziel: Owner-/Visit-Guards, Tab-Erhaltung und System Back zum Start-Stack.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.add
import de.rogallab.mobile.shared.ui.navigation.remove
import de.rogallab.mobile.shared.ui.navigation.logNavigationOperation

// Navigationsregeln auf den State anwenden, ohne fachliche Aktionen oder Persistenz auszuführen.
class MultiNavigator(
   private val navigationState: MultiNavigationState,
) {
   fun selectTab(key: TopLevelKey) {
      // Beim Destinationswechsel jeden Backstack erhalten, auch bei erneuter Auswahl.
      navigationState.selectedTopLevelState.value = key
      logNavigationOperation("select tab", key, navigationState.backStack)
   }

   fun navigateTo(
      owner: TopLevelKey,
      from: NavKey,
      destination: NavKey,
   ): Boolean {
      // Callbacks verdeckter Entries, inaktiver Owner oder älterer Besuche ignorieren.
      if (!navigationState.isActive(owner = owner, key = from)) return false
      add(
         destination = destination,
         backStack = navigationState.backStacks.getValue(owner),
      )
      return true
   }

   fun navigateBack(
      owner: TopLevelKey,
      from: NavKey,
      reason: PopReason = PopReason.CANCEL,
   ): Boolean {
      val stack = navigationState.backStacks.getValue(owner)

      // Nur der aktive Besuch darf sich schließen; der Root Entry muss erhalten bleiben.
      if (!navigationState.isActive(owner = owner, key = from) || stack.size <= 1) return false

      // Den Darstellungsgrund erst nach Annahme des angeforderten Pops ändern.
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   fun onSystemBack(): Boolean {
      // System Back behält sein bisheriges CANCEL-Verhalten, auch am Start-Root.
      navigationState.popReason = PopReason.CANCEL

      // Zuerst den gewählten Backstack poppen, bevor eine Rückkehr zum Start-Tab geprüft wird.
      if (navigationState.backStack.size > 1) {
         remove(navigationState.backStacks.getValue(navigationState.selectedTopLevel))
         return true
      }

      // Am Root Entry eines anderen Tabs zum Start-Tab zurückkehren, ohne Verlauf zu löschen.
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

      // Am Root Entry des Start-Tabs das Beenden der Activity dem Aufrufer überlassen.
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
 * MultiNavigator verarbeitet Navigationswünsche und verändert MultiNavigationState.
 * Besitzer und auslösender Key werden beim Callback-Aufruf geprüft; verdeckte
 * Einträge, fremde Stacks und veraltete Besuche dürfen nicht navigieren.
 * BackStackOperations erhält Root-Schutz und Logging. Der PopReason beschreibt
 * nur die Darstellung: SAVE nach akzeptierter fachlicher Rücknavigation,
 * CANCEL bei Zurück. Ein Pop folgt ausschließlich einem Navigationswunsch.
 * System-Zurück kehrt von einer anderen Tab-Wurzel zum erhaltenen Start-Stack
 * zurück; nur dessen Wurzel liefert false für Activity.finish().
 * Initialzustand und Operationen werden hier mit demselben Logger protokolliert.
 * Die Wiederwahl eines Tabs erhält dessen Historie und den PopReason.
 */
```

## multiple/MultiNavDisplay.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `a4e7efb960229569fd9fd3de5d7a37201958ece39cdaca8075e93cdea49890ad`. Noch nicht committed.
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

// Owner-gebundene Entries anzeigen; Navigationsoperationen bleiben hinter dem Back-Callback.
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
 * MultiNavDisplay zeigt die von NavigationEntries erzeugten Entries an.
 * Die Extension MultiNavigationState.toDecoratedEntries erhält Decorators je Stack,
 * Besitzer-Zuordnung und Start-Stack-Präfix für System Back und Predictive Back.
 * Die App übergibt die Animationsdauer; hier verbleiben Transitionen und Back.
 * MultiNavigator führt die Back-Operation aus; nur false an der Start-Wurzel beendet
 * die Activity. Fachliche Aktionen und Stack-Mutationen gehören nicht hierher.
 */
```

## multiple/NavigationEntries.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `8e3cf2707deb20a83cbbaa91a376b450e80e83820206ceffc33edde1f18d22ff`. Noch nicht committed.
Lernziel: Jede Historie unabhängig dekorieren und das Start-Präfix zusammensetzen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

// Alle Backstacks dekorieren, bevor die anzuzeigenden Entries gewählt werden.
@Composable
fun MultiNavigationState.toDecoratedEntries(
   entryProviderFor: (TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
   // Für JEDEN Backstack unabhängigen Saveable-State und ViewModelStores erhalten, auch im verdeckten Zustand.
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

   // Der Start-Backstack bleibt einschließlich seiner Detail-Entries unterhalb des gewählten Backstacks.
   // Dies liefert auch die vorherige Szene für Predictive Back am Root Entry eines anderen Tabs.
   val start = startTopLevel
   val selected = selectedTopLevel
   return if (selected == start) entriesByTab.getValue(start)
   else entriesByTab.getValue(start) + entriesByTab.getValue(selected)
}

/*
 * Didaktik und Lernziele
 *
 * NavigationEntries übersetzt Navigationszustand in dekorierte Entries, ohne
 * Stacks, Auswahl oder PopReason zu verändern. stackFor liefert lesende, reaktive
 * Ansichten; Push, Pop und Tabwechsel werden dadurch bei der Komposition sichtbar.
 * Jeder Backstack behält unabhängig von seiner Sichtbarkeit eigene SaveableState-
 * und ViewModelStore-Decorators am selben Kompositionsort. Die Dekoration aller
 * Stacks erfolgt vor der Auswahl der anzuzeigenden Entries.
 * Der Provider wird an den Besitzer-Stack gebunden, nicht an den ausgewählten Tab.
 * Dadurch behalten verdeckte und restaurierte Entries ihre Herkunft und Guards.
 * Bei einem anderen Tab bleibt der gesamte Start-Stack als Präfix erhalten:
 * System Back und Predictive Back können dessen bisherige Destination zeigen.
 * MultiNavDisplay übernimmt nur Darstellung, Transitionen und System-Back-Callback.
 */
```

## multiple/RememberNavKey.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `1b8926cb939d7c990766d2348bbea152e5535e0870e9b4e344f28ee6bdf40bce`. Noch nicht committed.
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

// Eine typisierte Auswahl speichern; die Anwendung liefert die erlaubten konkreten Keys.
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

// Das Speicherformat an den vorhandenen Android-Serializer von Navigation 3 delegieren.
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
      // Ein lesbarer, aber nicht konfigurierter Key ist keine gültige ausgewählte Destination.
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
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `8396975a53260382fb5fb5a0a8f20ca017b37010d2c8b765b39056415a3a1d06`. Noch nicht committed.
Lernziel: Einen offenen technischen Vertrag von konkreten App-Keys trennen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey

// Jede Top-Level-Destination besitzt einen Backstack und beschreibt ein Bottom-Bar-Element.
// Die Anwendung definiert die konkreten Destinationen und ihre Reihenfolge;
// der erste Key ist der Start-Tab (Home).
interface TopLevelKey : NavKey {
   val icon: ImageVector
   @get:StringRes val labelRes: Int
}

/*
 * Didaktik und Lernziele
 *
 * Top-Level-Ziele sind eigene NavKeys. Sie sind Wurzel ihres Backstacks und
 * beschreiben zugleich ihren Eintrag in der BottomNavigation (Icon, Text).
 * Konkrete Keys implementieren diese offene Schnittstelle im Anwendungsmodul.
 * Icon und Resource-ID bleiben bei der Anwendung; Shared kennt keine App-Ressourcen.
 * Ein Icon pro Key genügt: NavigationBarItem hebt die Auswahl über selected hervor.
 */
```

## multiple/AppBottomNavigation.kt

Projekt: Shared
Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `49e977ea0c50b515c9094d525915feef8884a49ec9ac51d487f5c2ed5aa924bf`. Noch nicht committed.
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

// Auswahl und Navigationsoperationen bleiben beim Aufrufer.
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
 * Die Anwendung übergibt topLevelKeys; Icon und Text liefert der Key.
 * selected steuert die Material-3-Hervorhebung; das Icon bleibt unverändert.
 * Auswahl und Wechsel-Callback kommen aus AppNavigation; diese Komponente
 * kennt weder Backstacks noch fachliche ViewModels.
 */
```

## AppNavigation: A5_01_PeopleRoom3

Projekt: A5_01_PeopleRoom3
Pfad: [A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `091dd87de1bc7147bacad33c332bdf01b52a0f7503b27576a973f2d5fd43459d`. Noch nicht committed.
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

   // Das Listen-ViewModel überlebt einzelne Editorbesuche.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Meldungen, wartende Anfragen und Action-Callbacks oberhalb der Destinationen halten.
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
         // Editor innerhalb seines Entry-spezifischen ViewModelStore auflösen.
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
               // Validierung, Persistenz und Session-Abschluss wurden im Feature verarbeitet.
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
 * SingleNavigationState besitzt Zustand, SingleNavigator Operationen und Guards.
 * Das Listen-ViewModel lebt oberhalb der Ziele; der Editor gehört seinem Entry.
 * Snackbar-State und Controller-Scope überleben Zielwechsel. Nur der aktive
 * Besuch komponiert einen Host; dessen Timeout startet beim Hostwechsel neu.
 * Eine Löschbestätigung behält Listen-ViewModel und Person-ID. Erst ihre Action
 * sendet ConfirmRemove; Ablauf und Dismiss verändern keine Daten.
 * Der SingleNavigator kennt weder Repositories noch fachliche Bildsession-Regeln.
 * Toolbar-Save, System-Back-Cancel und Closing-Guards bleiben beim Feature.
 */
```

## AppNavigation: A5_02_UsedCarsRoom3

Projekt: A5_02_UsedCarsRoom3
Pfad: [A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `88516622ad3621493e714c2469a96ee07fa92d1df41af5b87226fb26a6d5cf3c`. Noch nicht committed.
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
   // State und Navigationsregeln überleben einzelne Destinationen.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Jede Liste besitzt ein ViewModel unabhängig von Detail-Visits und Tabwechseln.
   val peopleViewModel = koinViewModel<PeopleViewModel>()
   val carsViewModel = koinViewModel<CarsViewModel>()
   val tDrivesViewModel = koinViewModel<TDrivesViewModel>()

   // Der Controller-Scope hält aktuelle Meldungen, wartende Meldungen und Actions am Leben.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Jeden Entry an seinen tatsächlichen Historien-Owner binden, auch bei verborgenen Historien.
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
            // Der Decorator stellt für diesen Visit einen eigenen ViewModelStore bereit.
            val viewModel = koinViewModel<PersonViewModel> { parametersOf(key.personId) }
            PersonAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Save/Cancel sowie Busy-/Bildsession-Guards wurden bereits im Feature verarbeitet.
                  navigator.navigateBack(
                     owner = owner,
                     from = key,
                     reason = reason.toPopReason(),
                  )
               },
               onNavigateToCar = { carId ->
                  // Ein aus einer Person geöffnetes Fahrzeug bleibt in deren Historie.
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
            // Der Decorator stellt für diesen Visit einen eigenen ViewModelStore bereit.
            val viewModel = koinViewModel<CarViewModel> { parametersOf(key.carId) }
            CarAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Save/Cancel sowie Busy-/Bildsession-Guards wurden bereits im Feature verarbeitet.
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
            // Der Decorator stellt für diesen Visit einen eigenen ViewModelStore bereit.
            val viewModel = koinViewModel<TDriveViewModel> { parametersOf(key.tDriveId) }
            TDriveAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Save/Cancel sowie Busy-/Bildsession-Guards wurden bereits im Feature verarbeitet.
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

// Den abgeschlossenen fachlichen Close nur in den Darstellungsgrund überführen.
private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verdrahtet die sechs fachlichen Ziele, ihre ViewModels und Callbacks.
 * NavigationState hält drei Historien und die Auswahl; MultiNavigator prüft Besitzer
 * und auslösenden Besuch vor jeder Operation. NavigationEntries dekoriert alle
 * Historien dauerhaft, MultiNavDisplay übernimmt Darstellung, Transitionen und Back.
 * Die Listen-ViewModels leben oberhalb der Ziele; Detail-ViewModels gehören ihrem
 * konkreten Entry. Die fachlichen Koin-Parameter bleiben die jeweiligen IDs.
 * Person -> Fahrzeug bleibt im People-Stack. Fahrzeug-Back kehrt zur unveränderten
 * Person zurück. Personen-/Fahrzeugauswahl in Formularen bleibt fachliche UI.
 * Save und Cancel werden zuerst im Feature verarbeitet; Busy-Guards, Bildsession
 * und NavigationBackHandler bleiben in den Adaptern. Erst ein akzeptiertes Closing
 * meldet SAVE beziehungsweise CANCEL. Der MultiNavigator führt keine Fachlogik aus.
 * Snackbar-State und Controller-Scope überleben Ziel- und Bereichswechsel.
 * Actions behalten Listen-ViewModel und Entitäts-ID. Nur der aktive Entry zeigt
 * einen Host; beim Hostwechsel startet dessen akzeptierter Material-Timeout neu.
 * Scaffolds, FAB, BottomNavigation, IME und Insets bleiben bei den Adaptern.
 */
```

## AppNavigation: A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `9a6be268be55c10bd5b27c027846629d50b66e441de87454a6ecd0a7ea3e71f5`. Noch nicht committed.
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

   // Den Listen-UiState über Editorbesuche hinweg erhalten; Aktivierung startet einen neuen Read.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Meldungen, wartende Anfragen und Action-Callbacks oberhalb der Destinationen halten.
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
         // Editor innerhalb seines Entry-spezifischen ViewModelStore auflösen.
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
               // Validierung, Persistenz und Session-Abschluss wurden im Feature verarbeitet.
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
 * SingleNavigationState besitzt Zustand, SingleNavigator Operationen und Guards.
 * Das Listen-ViewModel lebt oberhalb der Ziele; der Editor gehört seinem Entry.
 * Snackbar-State und Controller-Scope überleben Zielwechsel. Nur der aktive
 * Besuch komponiert einen Host; dessen Timeout startet beim Hostwechsel neu.
 * Eine Löschbestätigung behält Listen-ViewModel und Person-ID. Erst ihre Action
 * sendet ConfirmRemove; Ablauf und Dismiss verändern keine Daten.
 * REST, One-Shot Reads und Serverbilder bleiben in ihren bestehenden Datenports
 * und Use Cases. Der Navigator kennt weder Netzwerk noch Bildsession-Regeln.
 * Toolbar-Save, System-Back-Cancel und Closing-Guards bleiben beim Feature.
 */
```

## AppNavigation: A5_11_NewsApiRetrofit

Projekt: A5_11_NewsApiRetrofit
Pfad: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `b823992a7f720fe75344e0de00f25462363e218135ab3f13f4ed8ccde0fe3221`. Noch nicht committed.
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

   // State-Verwaltung von Navigationsregeln trennen; beide liegen oberhalb der Destinationen.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Listen-ViewModels leben oberhalb der Navigation und überleben deshalb Tabwechsel.
   val newsViewModel = koinViewModel<NewsViewModel>()
   val articlesViewModel = koinViewModel<ArticlesViewModel>()

   // Gemeinsamer Snackbar-State; der Controller überlebt Destinations- und Tabwechsel.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Den initialen oder wiederhergestellten Zustand jedes Backstacks einmal protokollieren.
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Jeden Provider an seinen Backstack-Owner binden, auch bei verdeckten Backstacks.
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
            // Das Detail-ViewModel gehört zu diesem Entry (ViewModelStore-Decorator).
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

## AppNavigation: A5_12_NewsApiPagingRetrofit

Projekt: A5_12_NewsApiPagingRetrofit
Pfad: [A5_12_NewsApiPagingRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_12_NewsApiPagingRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `44abb60133b9ef77f44928eadff7625b0913b118cf61a9a3a0441355ae432b3a`. Noch nicht committed.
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

   // State-Verwaltung von Navigationsregeln trennen; beide liegen oberhalb der Destinationen.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Listen-ViewModels leben oberhalb der Navigation und überleben deshalb Tabwechsel.
   // NewsViewModel erhält auch cachedIn-Seiten; die Navigation schickt die Abfrage niemals erneut ab.
   val newsViewModel = koinViewModel<NewsViewModel>()
   val articlesViewModel = koinViewModel<ArticlesViewModel>()

   // Gemeinsamer Snackbar-State; der Controller überlebt Destinations- und Tabwechsel.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)

   // Den initialen oder wiederhergestellten Zustand jedes Backstacks einmal protokollieren.
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Jeden Provider an seinen Backstack-Owner binden, auch bei verdeckten Backstacks.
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
            // Das Detail-ViewModel gehört zu diesem Entry (ViewModelStore-Decorator).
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
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `2b695a50532e475f4008a6b484b876816ca36aba3bcdcd14957cc8094ea4e294`. Noch nicht committed.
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

// Die gemeinsamen Grundfunktionen ohne fachliche Modelle, Compose oder Persistenz prüfen.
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
 * Die bestehenden Prüfziele aus Single- und Multiple-Projekten werden vereinigt.
 * Logging und resultierende Stack-Größe sind Teil der technischen Beobachtbarkeit.
 * Die lokalen Helper-Tests bleiben bis zur jeweiligen Variantenmigration bestehen.
 */
```

## MultiNavigationStateTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationStateTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `bc4ecdfe5e5ab60286d870899d20a87ce54dfd0609cb2babaacc56164998bbe5`. Noch nicht committed.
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

// State-Abfragen und öffentliche Ansicht, ohne Navigationsbefehle oder fachliche ViewModels.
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
 * MultiNavigationState beschreibt Zustand: Startseite, gespeicherter TopLevelKey,
 * Besitzer-Stacks, aktiver Entry und PopReason. Die Tests brauchen keine UI,
 * Navigationseffekte, ViewModels oder Persistenz.
 * Wertgleiche wiederhergestellte Besuche bleiben aktiv; neue Besuchs-IDs nicht.
 * Unveränderbare Ansichten verhindern UI-Mutationen und behalten Snapshot-Reads.
 */
```

## MultiNavigatorTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigatorTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `89d93a2080f004fa89fc1d19fb7fc143a00d786234dc594a1e9b074dd314f186`. Noch nicht committed.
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

// Navigationsregeln mit State-Abfragen; keine fachlichen ViewModels oder I/O.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MultiNavigatorTest {

   // Detail-Destination mit Visit-ID, etwa ArticleKey, DetailKey oder DetailKey.
   private data class VisitKey(
      val id: String,
      val entryId: String = UUID.randomUUID().toString(),
   ) : NavKey

   private val home = topLevelKeys.first()
   private val other = topLevelKeys.last()

   // Dieselbe Struktur wie rememberNavigationState, jedoch mit einfachen Listen.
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
      // Zweiter Klick auf die Liste, während das Detail bereits oben liegt (Doppelklick).
      assertFalse(navigator.navigateTo(owner = home, from = home, destination = VisitKey(id = "a")))
      assertEquals(listOf(home, first), state.backStack)
   }

   @Test fun lateEffectOfAnOutgoingTab_cannotPushIntoAnyStack() {
      val state = newState()
      val navigator = MultiNavigator(state)
      navigator.selectTab(other)

      // Der Start-Root liegt weiterhin oben in seinem Backstack, sein Tab ist aber nicht mehr gewählt.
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
      assertFalse(state.isActive(owner = home, key = home))     // Verdeckt
      assertFalse(state.isActive(owner = other, key = visit))   // Falscher Owner

      navigator.selectTab(other)
      assertFalse(state.isActive(owner = home, key = visit))    // Owner nicht ausgewählt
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

      // Am Root Entry des Start-Tabs beendet der Aufrufer die Activity.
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
      // Das bisherige Root-Back-Verhalten erhalten: CANCEL wird vor Rückgabe von false zurückgesetzt.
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
 * MultiNavigator wird mit MultiNavigationState, einfachen Listen und MutableState<TopLevelKey> geprüft.
 * Die ursprünglichen Operationsprüfungen bleiben erhalten: Besitzer- und Besuchs-
 * Guards, Tab-Historien, Root-Schutz, SAVE/CANCEL und System-Back zur Startseite.
 * Hinzu kommen abgewiesene Callbacks nach SAVE, unveränderte Reselect-Regeln
 * und der Nachweis des bestehenden Loggers für Initialzustand, Push und Pop.
 * Reine Zustandsabfragen werden separat in NavigationStateTest geprüft.
 */
```

## RememberNavKeyTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKeyTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `885d55a37c3f46a9f29f8d60fa27c5932529ebd6dc6cb08e37e6f8e3e3ddef53`. Noch nicht committed.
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
         // Derselbe Serializer verwendet das Klassenname/Key-Format von Navigation 3, niemals einen Tab-Index.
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
 * Alle drei Bereichs-Keys werden mit dem produktiven Serializer gespeichert.
 * StateRestorationTester erzeugt neue Auswahl- und Stack-Instanzen. Fachliche IDs,
 * Besuchsidentität und Historienbesitzer bleiben einschließlich Person -> Fahrzeug
 * erhalten. Dies ist ein Saveable-State-Restore, kein vollständiger Prozesstod.
 */
```

## TopLevelKeyTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKeyTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `a23f8c97598e79f4f47898d8865fb0ddd6e1ad37cf432831af35b73fa3436425`. Noch nicht committed.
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

// Top-Level-Beschreibungen und Backstack-Zuordnung ausschließlich mit topLevelKeys prüfen.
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
 * TopLevelKeys sind Navigationsziele und Beschreibung der BottomNavigation zugleich.
 * Der Test sichert eindeutige Tabs, Texte und Icons sowie Startdestination und Stack-Zuordnung.
 * Reihenfolge und Serialisierung der konkreten Keys prüft NavigationKeysTest.
 */
```

## SingleNavigationStateTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `61f6909eed4be4c56c0922465499ced1aba0f3048ecc6176f49ef9dbd7a83397`. Noch nicht committed.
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
 * Wertgleiche restaurierte Keys bezeichnen denselben Besuch; gleiche Fach-IDs
 * ohne gleiche entryId reichen für Aktivität nicht aus.
 */
```

## SingleNavigatorTest (test)

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `48a6bc805c627cf9001f0f0f8be8c227c9589a8c556aa6d8717c77fa508e8e00`. Noch nicht committed.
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
 * Der SingleNavigator besitzt Regeln, keine fachlichen Speicher- oder Bildoperationen.
 * Tests prüfen Callbacks zum Ausführungszeitpunkt, Root-Schutz und Logging.
 * Anders als bei mehreren Backstacks verändert System Back an der Wurzel
 * weder Stack noch PopReason und meldet false an die Darstellung zurück.
 */
```

## AppBottomNavigationTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigationTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `730de95eef24983db15ed88b7dde51ad218a128a2815e410cdd62b2af48428f5`. Noch nicht committed.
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

// App-unabhängig: Verwendet nur topLevelKeys. In jedem Projekt identisch.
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
      // v2-Regel (StandardTestDispatcher): Eingereihte Arbeit vor einfachen Assertions ausführen lassen.
      compose.waitForIdle()

      assertEquals(listOf(other), clicks)
      // Zustandslos: Die Auswahl ändert sich erst, wenn AppNavigation einen neuen Key übergibt.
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
 * AppBottomNavigation ist zustandslos: Sie zeigt die übergebene Auswahl an
 * und meldet Klicks nur über den Callback. Die Einträge entstehen aus topLevelKeys.
 * Die v2-ComposeRule reiht Arbeit ein (StandardTestDispatcher). onNode-Assertions
 * warten selbst auf Idle; vor normalen JUnit-Assertions steht waitForIdle().
 */
```

## MultiNavDisplayTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplayTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `80c447a66417a68b92799cdad93c0c598405d312ca11a7597ecfb86d72b476e9`. Noch nicht committed.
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
 * Der produktive MultiNavDisplay verbindet Entry-Zusammensetzung und System Back.
 * An einer fremden Tab-Wurzel erscheint zuerst der erhaltene Start-Stack.
 * Die getrennten Decorator-/Store-Prüfungen stehen in NavigationEntriesTest.
 */
```

## MultiNavigationRestorationTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationRestorationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationRestorationTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `90479645f2f748d1940c3f5e8e4991828ec3e788ebb2c90f1b014ef93850bbdb`. Noch nicht committed.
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
 * Alle drei Bereichs-Keys werden mit dem produktiven Serializer gespeichert.
 * StateRestorationTester erzeugt neue Auswahl- und Stack-Instanzen. Fachliche IDs,
 * Besuchsidentität und Historienbesitzer bleiben einschließlich Person -> Fahrzeug
 * erhalten. Dies ist ein Saveable-State-Restore, kein vollständiger Prozesstod.
 */
```

## NavigationEntriesTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntriesTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `1f6c7cf8f60333eed693eaa798e3bfcfc131e25c4b7c5f1ed063f7cf1cc5503b`. Noch nicht committed.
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

// Produktive Decorators und NavDisplay unter Compose, ohne fachliche ViewModels oder I/O.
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
         // Der verdeckte Backstack besitzt bereits vor seiner ersten Auswahl eigene dekorierte Entries.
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
      // Dekorierte Ausgabe direkt prüfen: Doppelte Content-Keys werden nicht als eine UI-Szene dargestellt.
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
 * Diese Compose-Tests verwenden die produktive Extension mit ihren echten
 * Decorators und NavDisplay. Metadaten des Test-Providers machen Besitzer und
 * Eintragsreihenfolge sichtbar, ohne Produktivschnittstellen für Tests einzuführen.
 * Ein wirklich aus der Komposition entfernter Entry erhält beim Wiederanzeigen
 * denselben ViewModelStore und Saveable State einschließlich LazyList-Position.
 * Erst Pop räumt sein ViewModel auf; ein neuer Besuch startet mit frischem Zustand.
 * Gleiche Keys in verschiedenen Stacks behalten getrennte Provider-Besitzer.
 * Der Test dieses Falls untersucht die dekorierte Liste, nicht doppelte UI-Szenen.
 */
```

## SingleNavDisplayTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `a78610655ac2af309f4c29fa0ed526e7cfd1e0962134dccea8f96ca43663e7c3`. Noch nicht committed.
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

// Echtes Display und echte Decorators prüfen, ohne fachliche Persistenz oder Bildoperationen.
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
 * Die Tests verwenden SingleNavDisplay samt produktiver Decorators.
 * Ein wirklich verdeckter Entry verliert seine Komposition, behält aber
 * ViewModelStore, Saveable State und Scrollposition. Erst Pop räumt den Store
 * auf; ein neuer Besuch derselben Person beginnt mit einem frischen ViewModel.
 */
```

## SingleNavigationRestorationTest (androidTest)

Projekt: Shared
Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationRestorationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationRestorationTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `811d0206bc4c63ed3767eed520fe8d4d992c94a5a4ceb65e78a76d5b136382ff`. Noch nicht committed.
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
         // PopReason ist flüchtiger Darstellungs-State, keine gespeicherte Navigationshistorie.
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
 * StateRestorationTester speichert und restauriert den Zustand der tatsächlichen
 * Factory mit rememberNavBackStack. Der Test übergibt keine vorrestaurierte Liste
 * an einen Konstruktor. Er prüft Besuchsidentität und Guards nach Wiederherstellung.
 * Dies ist Saveable-State-Restore, kein vollständiger Android-Process-Death-Test.
 */
```

Die Fixture-Quellen [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt) und [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt) sind byteidentisch. Sie liegen absichtlich in getrennten Test-Source-Sets; die folgende vollständige Kopie gilt für beide.

## SingleTestKeys

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `7f2710977047e69766d76ce15b21ad152657eebf7cfdcf5b506aa2fbc142ac5a`. Noch nicht committed.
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
 * Technische TestKeys trennen fachliche Identität und serialisierte Besuchsidentität.
 * Shared benötigt keine Keys einer konkreten Anwendung.
 */
```

Die Fixture-Quellen [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt) und [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt) sind byteidentisch. Sie liegen absichtlich in getrennten Test-Source-Sets; die folgende vollständige Kopie gilt für beide.

## MultiTestKeys

Projekt: Shared
Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiTestKeys.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `99f89bd4a9fbf3547d879105dd9612ca2351b587fd232b1a72d924225ec43d4d`. Noch nicht committed.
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
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `1caed92c24822b5f530b888c1b911b1e1fb17ef35bc125e464abdbe9e8fc97a7`. Noch nicht committed.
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
         // PopReason ist flüchtiger Darstellungs-State, keine gespeicherte Navigationshistorie.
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
 * StateRestorationTester speichert und restauriert den Zustand der tatsächlichen
 * Factory mit rememberNavBackStack. Der Test übergibt keine vorrestaurierte Liste
 * an einen Konstruktor. Er prüft Besuchsidentität und Guards nach Wiederherstellung.
 * Dies ist Saveable-State-Restore, kein vollständiger Android-Process-Death-Test.
 */
```

## Restoration: A5_02_UsedCarsRoom3

Projekt: A5_02_UsedCarsRoom3
Pfad: [A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_02_UsedCarsRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `fcda97eef54d9c89797f7532c2d4e8335aea05d51749222f7453717b44da5e61`. Noch nicht committed.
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
 * StateRestorationTester erzeugt neue Auswahl- und Stack-Instanzen. Fachliche IDs,
 * Besuchsidentität und Historienbesitzer bleiben einschließlich Person -> Fahrzeug
 * erhalten. Dies ist ein Saveable-State-Restore, kein vollständiger Prozesstod.
 */
```

## Restoration: A5_10_PeopleRetrofit

Projekt: A5_10_PeopleRetrofit
Pfad: [A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `1caed92c24822b5f530b888c1b911b1e1fb17ef35bc125e464abdbe9e8fc97a7`. Noch nicht committed.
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
         // PopReason ist flüchtiger Darstellungs-State, keine gespeicherte Navigationshistorie.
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
 * StateRestorationTester speichert und restauriert den Zustand der tatsächlichen
 * Factory mit rememberNavBackStack. Der Test übergibt keine vorrestaurierte Liste
 * an einen Konstruktor. Er prüft Besuchsidentität und Guards nach Wiederherstellung.
 * Dies ist Saveable-State-Restore, kein vollständiger Android-Process-Death-Test.
 */
```

## Restoration: A5_11_NewsApiRetrofit

Projekt: A5_11_NewsApiRetrofit
Pfad: [A5_11_NewsApiRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_11_NewsApiRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `1118a21e4344ccf5fcb2907f129a75dd1d5999e6cbf0a155a467358c6c9993e7`. Noch nicht committed.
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

## Restoration: A5_12_NewsApiPagingRetrofit

Projekt: A5_12_NewsApiPagingRetrofit
Pfad: [A5_12_NewsApiPagingRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_12_NewsApiPagingRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt)
Version: AP 8b, sprachlich konsolidierter Arbeitsstand auf Basis 088ff8ed; SHA-256: `1118a21e4344ccf5fcb2907f129a75dd1d5999e6cbf0a155a467358c6c9993e7`. Noch nicht committed.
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
