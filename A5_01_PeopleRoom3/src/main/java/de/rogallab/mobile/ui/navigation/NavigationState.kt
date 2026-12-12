package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.shared.ui.navigation.PopReason
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import java.util.Collections

// Hold navigation data; Navigator applies navigation operations.
@Stable
class NavigationState internal constructor(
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
fun rememberNavigationState(): NavigationState {
   val backStack = rememberNavBackStack(PeopleKey)

   return remember(backStack) {
      NavigationState(mutableBackStack = backStack)
   }
}

/*
 * Didaktik und Lernziele
 *
 * NavigationState besitzt einen gespeicherten Backstack und den PopReason.
 * Die öffentliche Ansicht ist unveränderbar und bleibt reaktiv.
 * Navigator prüft Navigationswünsche und verändert den Zustand.
 * Eine Bereichsauswahl und Besitzer-Zuordnung werden hier nicht benötigt.
 */
