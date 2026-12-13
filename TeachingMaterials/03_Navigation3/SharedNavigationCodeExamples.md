# Shared Navigation: implementierte Quellen und Multiple-Entwürfe

**Stand AP 7b.2: gemeinsame Helfer und Single-Variante implementiert. Die Multiple-Variante und ihre Integrationsbeispiele bleiben Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Basis: `c458552e`. Die existierenden Anwendungsdateien bleiben die getesteten Referenzen. Die gemeinsamen Dateien wurden in AP 7b.1, die Single-Dateien und A5_01-/A5_10-Integrationen in AP 7b.2 implementiert. Nur die Multiple-Entwürfe sind noch nicht produktiv implementiert. Erforderliche Signaturen und Abläufe wurden gegen den vorhandenen Quellcode geprüft; Ausführungsnachweise gehören zu AP 7b.

## BackStackOperations.kt

**AP 7b.1 – produktiver Shared-Quellcode. Prüfnachweise: SharedNavigationValidation7b1.md.**

Produktiver Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperations.kt`.
Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/BackStackOperations.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/BackStackOperations.kt); SHA-256 der produktiven Shared-Datei: `92df3d2fd934ed3fcd07f2fa7d01838279bcb98ab2672432685403bd337601d9`.

Umgesetzt: ausschließlich das Package geändert; Sichtbarkeit, Algorithmen, Logging und Kommentare unverändert. Ausgangsreferenz: c458552e, A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/BackStackOperations.kt.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.domain.utilities.Alog

private const val TAG = "<-AppNavigation"

// Append a key to make it the current destination; the entry provider creates its UI.
internal fun add(
   destination: NavKey,
   backStack: MutableList<NavKey>,
) {
   // The back stack stores destination keys rather than screens or domain objects.
   backStack.add(destination)

   logNavigationOperation("add", destination, backStack)
}

// Removes the current destination while preserving the root destination.
internal fun remove(
   backStack: MutableList<NavKey>,
) {
   if (backStack.size > 1) {
      // Returning to the previous key must never remove the root list destination.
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

// Logs one navigation operation and the complete current back stack.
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

**AP 7b.1 – produktiver Shared-Quellcode. Prüfnachweise: SharedNavigationValidation7b1.md.**

Produktiver Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt`.
Referenz: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/NavigationAnimations.kt); SHA-256 der produktiven Shared-Datei: `04efe00aae555964e7462a458ab6e2afd20180138d6ab3deb7027392895ec1e8`.

Umgesetzt: ausschließlich das Package geändert; Sichtbarkeit, Algorithmen, Logging und Kommentare unverändert. Ausgangsreferenz: c458552e, A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/NavigationAnimations.kt.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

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

// Choose NavDisplay transitions from direction and the completed action.
// Choosing an animation never performs Save, Cancel or a stack mutation.
class NavigationAnimations(private val animationDuration: Int) {

   // Forward navigation:
   // - The new screen enters from the right.
   // - The current screen exits to the left.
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

   // Back navigation uses a different animation for Save and Cancel.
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

   // Predictive back uses scale and fade to make the gesture visible.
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

**AP 7b.1 – produktiver Shared-Quellcode. Prüfnachweise: SharedNavigationValidation7b1.md.**

Produktiver Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt`.
Referenz: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/PopReason.kt); SHA-256 der produktiven Shared-Datei: `21add5ea556ea15ca8cc02be099c60f945b4b981872c9b26f5e5f9ffec630de5`.

Umgesetzt: ausschließlich das Package geändert; Sichtbarkeit, Algorithmen, Logging und Kommentare unverändert. Ausgangsreferenz: c458552e, A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/PopReason.kt.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation

// Choose a pop animation; this value does not execute Save or Cancel.
enum class PopReason {
   SAVE,
   CANCEL,
}
```

## single/SingleNavigationState.kt

**AP 7b.2 – implementierter Quellcode; aktuelle Prüfnachweise in SharedNavigationValidation7b2.md.**

Produktiver Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationState.kt).
SHA-256: `df6c06a39c00c920288802b944ba808736466bc9190417274effdbb37c93284c`. Arbeitsstand AP 7b.2 auf Basis von c525b58c; noch kein neuer Commit.

Die Single-Variante verwendet explizite Anwendungskonfiguration und modulintern veränderbare Backstacks. Keine fachliche Verarbeitung wurde nach Shared verschoben.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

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
   // Keep Snapshot reads live while preventing mutation through the UI API.
   val backStack: List<NavKey> =
      Collections.unmodifiableList(mutableBackStack)

   var popReason by mutableStateOf(PopReason.CANCEL)
      internal set

   // Restored equal keys identify the same serialized visit.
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

**AP 7b.2 – implementierter Quellcode; aktuelle Prüfnachweise in SharedNavigationValidation7b2.md.**

Produktiver Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigator.kt).
SHA-256: `2a56ea1922cbd9dbccc3ac8b1f118d4b4d79f4d867471d11f28614613e93096c`. Arbeitsstand AP 7b.2 auf Basis von c525b58c; noch kein neuer Commit.

Die Single-Variante verwendet explizite Anwendungskonfiguration und modulintern veränderbare Backstacks. Keine fachliche Verarbeitung wurde nach Shared verschoben.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.single

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.add
import de.rogallab.mobile.shared.ui.navigation.remove
import de.rogallab.mobile.shared.ui.navigation.logNavigationOperation

// Apply navigation rules without performing feature actions.
class SingleNavigator(
   private val navigationState: SingleNavigationState,
) {
   fun navigateTo(
      from: NavKey,
      destination: NavKey,
   ): Boolean {
      // Ignore callbacks from covered, removed or superseded visits.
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

      // Only the active visit may close itself; preserve the root.
      if (!navigationState.isActive(from) || stack.size <= 1) {
         return false
      }

      // Set the presentation reason only after accepting the pop.
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   fun onSystemBack(): Boolean {
      val from = navigationState.backStack.lastOrNull() ?: return false

      // At the root navigateBack returns false without changing state.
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

## multiple/MultiNavigator.kt

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigator.kt`.
Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/Navigator.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/Navigator.kt); SHA-256 der bestehenden Referenz: `dae9ab0f4af61312ede5c18655e85f9ed87f93c5f44a2c777599cd62fba96393`.

Erforderliche Änderungen: Neues Package/Klassenname und gemeinsame Helper-Imports. Owner-, Visit-, Root- und System-Back-Regeln unverändert.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.add
import de.rogallab.mobile.shared.ui.navigation.remove
import de.rogallab.mobile.shared.ui.navigation.logNavigationOperation

// Apply navigation rules to state without performing feature actions or persistence.
class MultiNavigator(
   private val navigationState: MultiNavigationState,
) {
   fun selectTab(key: TopLevelKey) {
      // Preserve every stack when switching to another destination, including reselect.
      navigationState.selectedTopLevelState.value = key
      logNavigationOperation("select tab", key, navigationState.backStack)
   }

   fun navigateTo(
      owner: TopLevelKey,
      from: NavKey,
      destination: NavKey,
   ): Boolean {
      // Ignore callbacks from covered entries, inactive owners or older visits.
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

      // Only the active visit may close itself, and the root must remain.
      if (!navigationState.isActive(owner = owner, key = from) || stack.size <= 1) return false

      // Change the presentation reason only after accepting the requested pop.
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   fun onSystemBack(): Boolean {
      // System Back keeps its existing CANCEL behavior, including at the start root.
      navigationState.popReason = PopReason.CANCEL

      // Pop the selected stack before considering a return to the start tab.
      if (navigationState.backStack.size > 1) {
         remove(navigationState.backStacks.getValue(navigationState.selectedTopLevel))
         return true
      }

      // At another tab's root, return to the start tab without clearing any history.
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

      // At the start tab's root, let the caller finish the activity.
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
 * Anders als im Android-Rezept gibt es keine neuen Reselect-Ereignisse.
 */
```

## single/SingleNavDisplay.kt

**AP 7b.2 – implementierter Quellcode; aktuelle Prüfnachweise in SharedNavigationValidation7b2.md.**

Produktiver Pfad: [Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt](../../Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplay.kt).
SHA-256: `689dd17b01aa9573d85311eaade88b0cd74154912bce76d206ff4abc64ef7eaf`. Arbeitsstand AP 7b.2 auf Basis von c525b58c; noch kein neuer Commit.

Die Single-Variante verwendet explizite Anwendungskonfiguration und modulintern veränderbare Backstacks. Keine fachliche Verarbeitung wurde nach Shared verschoben.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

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

   // Keep both decorators at one permanent composition location.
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

## multiple/MultiNavDisplay.kt

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavDisplay.kt`.
Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavDisplay.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavDisplay.kt); SHA-256 der bestehenden Referenz: `ba7870e7170798ef38b9aec945163c4c44cb4001b74f35b837505973cdbdfa8a`.

Erforderliche Änderungen: Neues Package/Funktionsname und explizite animationDuration; Koin/AppTiming entfernen. Start-Präfix, Activity-Verhalten und Animationen beibehalten.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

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

// Display owner-bound entries; navigation operations remain behind the Back callback.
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

## multiple/MultiNavigationState.kt

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/MultiNavigationState.kt`.
Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/NavigationState.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/NavigationState.kt); SHA-256 der bestehenden Referenz: `fc3e3aef8c163842287e3257ac1e8effe29a09af591c8a327bdf01a7aa257bea`.

Erforderliche Änderungen: Statische geordnete TopLevelKeys als Parameter und schreibgeschützte Konfiguration; leere/duplizierte/dynamisch geänderte Konfiguration abweisen. Factory/Klasse umbenennen.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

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

// Hold static configuration, navigation state and reactive queries.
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

   // The selected owner and complete visit identity must match at query time.
   fun isActive(
      owner: TopLevelKey,
      key: NavKey,
   ): Boolean =
      selectedTopLevel == owner && stackFor(owner).lastOrNull() == key
}

// Configuration and its order remain static for this composition's lifetime.
@Composable
fun rememberMultiNavigationState(
   topLevelKeys: List<TopLevelKey>,
): MultiNavigationState {
   require(topLevelKeys.isNotEmpty()) { "Configure at least one top-level destination." }
   require(topLevelKeys.distinct().size == topLevelKeys.size) { "Top-level keys must be distinct." }
   val configuredKeys = remember { topLevelKeys.toList() }
   require(configuredKeys == topLevelKeys) { "Top-level configuration must remain static." }

   // Preserve the reference implementation's fixed composition order.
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

## multiple/TopLevelKey.kt

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/TopLevelKey.kt`.
Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/TopLevelKey.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/TopLevelKey.kt); SHA-256 der bestehenden Referenz: `a6d8462ebf3b75f9cee45d242ad173d4ef2ccdd66d7ed061ead965ffa564cbb0`.

Erforderliche Änderungen: Neues Package und offene statt versiegelter Schnittstelle für app-lokale Implementierungen. icon und labelRes-Vertrag bleiben.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey

// Each top-level destination owns a back stack and describes one bottom-bar item.
// The application defines the concrete destinations and their order;
// the first key is the start tab (home).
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

## multiple/RememberNavKey.kt

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/RememberNavKey.kt`.
Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/RememberNavKey.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/RememberNavKey.kt); SHA-256 der bestehenden Referenz: `3f3d68b1b367fdca2e2473c18a7c51af7cc8bf3144216c4460a4dc72fe19bf5d`.

Erforderliche Änderungen: Geordnete Konfiguration explizit übergeben; Serializer wird eine internal Klasse statt globalem object. Bestehende Android-NavKeySerializer-Delegation und Fallback-Regel bleiben.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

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

// Persist a typed selection; the application supplies the allowed concrete keys.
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

// Delegate the wire format to Navigation 3's existing Android serializer.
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
      // A readable but unconfigured key is not a valid selected destination.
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
 * Modulübergreifende Restoration muss AP 7b zusätzlich nachweisen.
 */
```

## multiple/NavigationEntries.kt

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/NavigationEntries.kt`.
Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/NavigationEntries.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/NavigationEntries.kt); SHA-256 der bestehenden Referenz: `adb6c605dfe9df46f938b4fe2780d363f53103b56d4df9481bd6ba7fba838a7c`.

Erforderliche Änderungen: Neues Package; Extension auf MultiNavigationState; topLevelKeys aus dem State statt aus der Anwendung beziehen. Dekorationsreihenfolge und Start-Präfix bleiben.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

// Decorate all stacks before selecting the entries to display.
@Composable
fun MultiNavigationState.toDecoratedEntries(
   entryProviderFor: (TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
   // Keep independent saveable state and ViewModelStores for EVERY stack, even while hidden.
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

   // The start stack remains below the selected stack, including its detail entries.
   // This also supplies the previous scene for predictive Back at another tab's root.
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

## multiple/AppBottomNavigation.kt

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad: `Shared/src/main/java/de/rogallab/mobile/shared/ui/navigation/multiple/AppBottomNavigation.kt`.
Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppBottomNavigation.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppBottomNavigation.kt); SHA-256 der bestehenden Referenz: `6d07d5fa30366f2477a441540039c5edb410e103d616ee7dd8f1660e8078adf5`.

Erforderliche Änderungen: Neues Package; topLevelKeys als Parameter statt globalem App-Import. Stateless Material-3-Darstellung und Callback bleiben.

Lernziel: Zustand, Operation, Darstellung und Anwendungskonfiguration getrennt nachvollziehen.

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

// Selection and navigation operations remain with the caller.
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

## Anwendung: A5_01_PeopleRoom3

**AP 7b.2 – implementierter Quellcode; aktuelle Prüfnachweise in SharedNavigationValidation7b2.md.**

Produktiver Pfad: [A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_01_PeopleRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt).
SHA-256: `45115fe1e43ded3fb43febfa144cae01ba52d14c848e6e71db1d04b0cd1cd07b`. Arbeitsstand AP 7b.2 auf Basis von c525b58c; noch kein neuer Commit.

Die Single-Variante verwendet explizite Anwendungskonfiguration und modulintern veränderbare Backstacks. Keine fachliche Verarbeitung wurde nach Shared verschoben.

Lernziel: Fachliche Verdrahtung lokal belassen.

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

   // The list ViewModel outlives individual editor visits.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Keep messages, queued requests and action callbacks above destinations.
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
         // Resolve the editor inside its entry-specific ViewModelStore.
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
               // Validation, persistence and session closing happened in the feature.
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

## Anwendung: A5_10_PeopleRetrofit

**AP 7b.2 – implementierter Quellcode; aktuelle Prüfnachweise in SharedNavigationValidation7b2.md.**

Produktiver Pfad: [A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_10_PeopleRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt).
SHA-256: `074b933a55fc5b54ea411fcb3d6da59a92aecf55db70c2eabce9e610b92e1ad6`. Arbeitsstand AP 7b.2 auf Basis von c525b58c; noch kein neuer Commit.

Die Single-Variante verwendet explizite Anwendungskonfiguration und modulintern veränderbare Backstacks. Keine fachliche Verarbeitung wurde nach Shared verschoben.

Lernziel: Fachliche Verdrahtung lokal belassen.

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

   // Retain the list UI state across editor visits; activation starts a new read.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Keep messages, queued requests and action callbacks above destinations.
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
         // Resolve the editor inside its entry-specific ViewModelStore.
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
               // Validation, persistence and session closing happened in the feature.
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

## Anwendung: A5_02_UsedCarsRoom3

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad bleibt `A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt`. Referenz: [A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_02_UsedCarsRoom3/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt).

Änderungen: neue Shared-Imports, parametrisierte Factory und explizite Animationsdauer. Koin-Parameter, EntryProvider, fachliche Callbacks, Snackbar-Scope und Listen-/Detail-Scoping bleiben erhalten. Lernziel: Fachliche Verdrahtung lokal belassen.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import org.koin.compose.koinInject
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import de.rogallab.mobile.ui.navigation.topLevelKeys
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.input_detail.comp.CarAdapter
import de.rogallab.mobile.ui.cars.list.CarsIntent
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.cars.list.comp.CarsAdapter
import de.rogallab.mobile.ui.navigation.CarKey
import de.rogallab.mobile.ui.navigation.CarsKey
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.ui.navigation.TDriveKey
import de.rogallab.mobile.ui.navigation.TDrivesKey
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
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
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   // State and navigation rules outlive individual destinations.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Lists have one ViewModel each, independent of detail visits and tab changes.
   val peopleViewModel = koinViewModel<PeopleViewModel>()
   val carsViewModel = koinViewModel<CarsViewModel>()
   val tDrivesViewModel = koinViewModel<TDrivesViewModel>()

   // The controller scope keeps current messages, queued messages and actions alive.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Bind every entry to its actual history owner, including hidden histories.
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
            // The decorator supplies a separate ViewModelStore for this visit.
            val viewModel = koinViewModel<PersonViewModel> { parametersOf(key.personId) }
            PersonAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Save/Cancel and busy/image-session guards have already run in the feature.
                  navigator.navigateBack(
                     owner = owner,
                     from = key,
                     reason = reason.toPopReason(),
                  )
               },
               onNavigateToCar = { carId ->
                  // A car opened from a person stays in that person's history.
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
            // The decorator supplies a separate ViewModelStore for this visit.
            val viewModel = koinViewModel<CarViewModel> { parametersOf(key.carId) }
            CarAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Save/Cancel and busy/image-session guards have already run in the feature.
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
            // The decorator supplies a separate ViewModelStore for this visit.
            val viewModel = koinViewModel<TDriveViewModel> { parametersOf(key.tDriveId) }
            TDriveAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Save/Cancel and busy/image-session guards have already run in the feature.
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

// Translate the completed feature close into the presentation reason only.
private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verdrahtet die sechs fachlichen Ziele, ihre ViewModels und Callbacks.
 * MultiNavigationState hält drei Historien und die Auswahl; MultiNavigator prüft Besitzer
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

## Anwendung: A5_11_NewsApiRetrofit

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad bleibt `A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt`. Referenz: [A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_11_NewsApiRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt).

Änderungen: neue Shared-Imports, parametrisierte Factory und explizite Animationsdauer. Koin-Parameter, EntryProvider, fachliche Callbacks, Snackbar-Scope und Listen-/Detail-Scoping bleiben erhalten. Lernziel: Fachliche Verdrahtung lokal belassen.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import org.koin.compose.koinInject
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import de.rogallab.mobile.ui.navigation.topLevelKeys
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.article.comp.ArticleAdapter
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.articles.comp.ArticlesAdapter
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsAdapter
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {

   // Separate state ownership from navigation rules; both live above the destinations.
   val timing = koinInject<AppTiming>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // List ViewModels live above the navigation, so they survive tab changes.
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
 * MultiNavigationState besitzt Stacks, Tab und PopReason, MultiNavigator Operationen und Guards.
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

## Anwendung: A5_12_NewsApiPagingRetrofit

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehener Pfad bleibt `A5_12_NewsApiPagingRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt`. Referenz: [A5_12_NewsApiPagingRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt](../../A5_12_NewsApiPagingRetrofit/src/main/java/de/rogallab/mobile/ui/navigation/comp/AppNavigation.kt).

Änderungen: neue Shared-Imports, parametrisierte Factory und explizite Animationsdauer. Koin-Parameter, EntryProvider, fachliche Callbacks, Snackbar-Scope und Listen-/Detail-Scoping bleiben erhalten. Lernziel: Fachliche Verdrahtung lokal belassen.

```kotlin
package de.rogallab.mobile.ui.navigation.comp

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import org.koin.compose.koinInject
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import de.rogallab.mobile.ui.navigation.topLevelKeys
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.article.comp.ArticleAdapter
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.articles.comp.ArticlesAdapter
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsAdapter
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
 * MultiNavigationState besitzt Stacks, Tab und PopReason, MultiNavigator Operationen und Guards.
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

## NavigationKeys und Adapter der Multiple-Anwendungen

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

In A5_02, A5_11 und A5_12 entfällt die lokale TopLevelKey-Datei erst mit AP 7b.3. In NavigationKeys.kt wird ausschließlich der Vertrag neu importiert:

```kotlin
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
```

Alle konkreten @Serializable-Keys, Labels, Icons, Getter ohne Backing Field, Geschäftsparameter und entryIds bleiben an ihrem bisherigen Ort mit unverändertem Klassennamen. Die geordnete app-eigene topLevelKeys-Liste bleibt erhalten.

PeopleAdapter, CarsAdapter und TDrivesAdapter von A5_02 sowie NewsAdapter und ArticlesAdapter von A5_11/A5_12 ersetzen die Imports von TopLevelKey/AppBottomNavigation und übergeben ihre app-eigene Liste. Der vollständige betroffene Aufruf lautet:

```kotlin
AppBottomNavigation(
   topLevelKeys = topLevelKeys,
   selectedTopLevel = selectedTopLevel,
   onTopLevelSelected = onTopLevelSelected,
)
```

Benötigte Imports (in der jeweiligen Anwendung):

```kotlin
import de.rogallab.mobile.shared.ui.navigation.multiple.AppBottomNavigation
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
```

Scaffold, FAB, Insets, IME, Adapter-Schnittstellen und fachliche Logik werden nicht umgebaut. In A5_10 bleiben Read/CancelRead ausschließlich im PeopleAdapter/PeopleViewModel.

## Serialisierbare technische TestKeys

**Architekturentwurf AP 7a – noch nicht implementiert und getestet.**

Vorgesehene Quelle: `Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/testing/TestKeys.kt`. Für instrumentierte Shared-Tests wird dieselbe kleine Definition in `src/androidTest/` mit Package `de.rogallab.mobile.shared.ui.navigation.androidtesting` verwendet. Kein neues Test-Fixtures-Plugin und keine produktiven TestKeys.

Referenz: bestehende NavigationKeys der Anwendungen; ersetzt deren Geschäftsmodelle nur in technischen Shared-Tests. Lernziel: generische Navigation mit echten serialisierbaren, offenen Root-Implementierungen testen.

```kotlin
package de.rogallab.mobile.shared.ui.navigation.testing

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data object TestSingleRoot : NavKey

@Serializable
data object TestStart : TopLevelKey {
   override val icon get() = Icons.Filled.Home
   override val labelRes get() = android.R.string.ok
}

@Serializable
data object TestSecond : TopLevelKey {
   override val icon get() = Icons.Filled.Search
   override val labelRes get() = android.R.string.cancel
}

@Serializable
data object TestThird : TopLevelKey {
   override val icon get() = Icons.Filled.Star
   override val labelRes get() = android.R.string.copy
}

@Serializable
data class TestVisit(
   val businessId: String,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * Drei Roots prüfen getrennte Historien ohne fachliche Modelle.
 * Derselbe businessId-Wert darf mehrere unterschiedliche Besuche besitzen.
 * UI-Eigenschaften sind Getter und kein serialisierter Zustand.
 * Anwendungsspezifische Key-Tests werden hierdurch nicht ersetzt.
 */
```

## Echter modulübergreifender Restoration-Test mit App-Keys

**AP 7b.2 – implementiert und auf Pixel_10 ausgeführt.**

Beide Anwendungen behalten diesen vollständigen Test mit ihren jeweils eigenen konkreten PeopleKey-/PersonKey-Klassen. Der Quelltext ist in beiden Modulen identisch, die serialisierten App-Klassen werden jedoch unabhängig in beiden Test-APKs geprüft. Keine interne Shared-Test-API.

Quelle: [A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_01_PeopleRoom3/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt); SHA-256: `37adcf0b957af8316a291d8a421a934de2e104278465aabf521744eed294ea08`.

Quelle: [A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt](../../A5_10_PeopleRetrofit/src/androidTest/java/de/rogallab/mobile/ui/navigation/NavigationRestorationTest.kt); SHA-256: `37adcf0b957af8316a291d8a421a934de2e104278465aabf521744eed294ea08`.

Lernziel: Öffentliche Shared-Factory mit echten serialisierbaren App-Keys, restaurierten Visit-Identitäten und Guards prüfen. Kein vollständiger Process-Death-Nachweis.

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
         // PopReason is transient presentation state, not persisted navigation history.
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

## Gemeinsamer BackStackOperationsTest – produktiv AP 7b.1

Produktiver Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/BackStackOperationsTest.kt). SHA-256: `70c59f23a3ef4cd9ec8acca87065bbec9cbdadaf768296d530fc6063ffef6cc3`.

Die sechs Tests vereinigen die bestehenden Root-, Unabhängigkeits-, Visit-, JSON- und Logging-Prüfziele. Die app-lokalen Helper-Tests bleiben bis zur jeweiligen Variantenmigration erhalten.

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

// Exercise the shared primitives without feature models, Compose or persistence.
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

## Technische Single-Tests – implementiert AP 7b.2

Die fünf folgenden Quellen sind produktive Tests beziehungsweise ihre technischen TestKeys. Die identischen TestKeys liegen in den getrennten Unit- und Android-Test-Source-Sets. App-Keys bleiben ausschließlich in den modulübergreifenden Anwendungstests.

### SingleTestKeys

Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleTestKeys.kt).
SHA-256: `7f2710977047e69766d76ce15b21ad152657eebf7cfdcf5b506aa2fbc142ac5a`. Version: AP 7b.2, Basis c525b58c.

Lernziel: Öffentliche Zustandsansicht, Visit-Guards, Restoration und Decorator-Lebensdauer mit unabhängigen technischen Keys prüfen.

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

### SingleNavigationStateTest

Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationStateTest.kt).
SHA-256: `61f6909eed4be4c56c0922465499ced1aba0f3048ecc6176f49ef9dbd7a83397`. Version: AP 7b.2, Basis c525b58c.

Lernziel: Öffentliche Zustandsansicht, Visit-Guards, Restoration und Decorator-Lebensdauer mit unabhängigen technischen Keys prüfen.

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

### SingleNavigatorTest

Pfad: [Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt](../../Shared/src/test/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigatorTest.kt).
SHA-256: `48a6bc805c627cf9001f0f0f8be8c227c9589a8c556aa6d8717c77fa508e8e00`. Version: AP 7b.2, Basis c525b58c.

Lernziel: Öffentliche Zustandsansicht, Visit-Guards, Restoration und Decorator-Lebensdauer mit unabhängigen technischen Keys prüfen.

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

### SingleNavDisplayTest

Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavDisplayTest.kt).
SHA-256: `31e60f8fde3c3b15f3b96d20236e48bb35c0d83868b5b32e15539b88d419ed9d`. Version: AP 7b.2, Basis c525b58c.

Lernziel: Öffentliche Zustandsansicht, Visit-Guards, Restoration und Decorator-Lebensdauer mit unabhängigen technischen Keys prüfen.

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

// Exercise the real display and decorators, without feature persistence or image operations.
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

### SingleNavigationRestorationTest

Pfad: [Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationRestorationTest.kt](../../Shared/src/androidTest/java/de/rogallab/mobile/shared/ui/navigation/single/SingleNavigationRestorationTest.kt).
SHA-256: `fd62143dfd13c62e06bd5f10c339a5f1a8ab9b83271f02b9a9bd1227cf3afea7`. Version: AP 7b.2, Basis c525b58c.

Lernziel: Öffentliche Zustandsansicht, Visit-Guards, Restoration und Decorator-Lebensdauer mit unabhängigen technischen Keys prüfen.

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
         // PopReason is transient presentation state, not persisted navigation history.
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
