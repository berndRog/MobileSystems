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
