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
