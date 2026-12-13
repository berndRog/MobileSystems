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
