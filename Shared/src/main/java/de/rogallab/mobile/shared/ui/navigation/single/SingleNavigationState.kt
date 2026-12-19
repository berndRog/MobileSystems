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
 * Didaktik
 * Der State hält den Backstack. Der SingleNavigator entscheidet, wann er
 * ihn ändert. Die Factory stellt einen gespeicherten Backstack wieder her.
 * Ein neuer State beginnt mit dem PopReason CANCEL.
 *
 * Lernziele
 * - Sie können Zustand und Navigationsregeln getrennt halten.
 */
