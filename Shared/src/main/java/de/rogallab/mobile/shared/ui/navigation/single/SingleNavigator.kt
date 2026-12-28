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
   private val _navigationState: SingleNavigationState,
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
      if (!_navigationState.isActive(from)) return false

      add(
         destination = destination,
         backStack = _navigationState.mutableBackStack,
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
      val stack = _navigationState.mutableBackStack

      // Nur der aktive Visit darf sich schließen.
      // Der Root Entry bleibt erhalten.
      if (!_navigationState.isActive(from) || stack.size <= 1) {
         return false
      }

      // Erst ein akzeptierter Pop übernimmt den neuen PopReason.
      _navigationState.popReason = reason
      remove(stack)
      return true
   }

   /**
    * Entfernt den obersten Entry mit CANCEL. Am Root Entry liefert die Funktion
    * `false` und lässt den PopReason unverändert.
    */
   fun onSystemBack(): Boolean {
      val from = _navigationState.backStack.lastOrNull() ?: return false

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
         destination = _navigationState.backStack.lastOrNull(),
         backStack = _navigationState.backStack,
      )
   }
}

/*
 * Didaktik
 * Jeder Callback nennt den NavKey, von dem er kommt. Der Navigator vergleicht
 * ihn mit dem obersten Key. Ein später Callback eines früheren Visits bleibt
 * so ohne Wirkung. Das gilt auch, wenn dieselbe Entität inzwischen erneut
 * geöffnet ist.
 *
 * Lernziele
 * - Sie können einen Callback an seinen Visit binden.
 */
