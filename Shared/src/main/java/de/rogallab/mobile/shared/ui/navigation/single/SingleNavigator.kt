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
