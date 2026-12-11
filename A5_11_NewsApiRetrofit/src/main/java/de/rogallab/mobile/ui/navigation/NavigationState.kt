package de.rogallab.mobile.ui.navigation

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
import java.util.Collections

/** Navigation data and reactive queries. Only Navigator applies navigation operations. */
@Stable
class NavigationState internal constructor(
   internal val backStacks: Map<TopLevelKey, MutableList<NavKey>>,
   internal val selectedTopLevelState: MutableState<TopLevelKey>,
) {
   // Stable, live views preserve Snapshot reads while preventing mutation through the UI API.
   private val stackViews: Map<TopLevelKey, List<NavKey>> =
      backStacks.mapValues { (_, stack) -> Collections.unmodifiableList(stack) }

   val selectedTopLevel: TopLevelKey
      get() = selectedTopLevelState.value

   /** Start tab (home): the first top-level key. */
   val startTopLevel: TopLevelKey
      get() = topLevelKeys.first()

   /** Selected stack; AppNavDisplay also retains the start stack as its prefix. */
   val backStack: List<NavKey>
      get() = stackFor(selectedTopLevel)

   /** Reason used by the pop transition; transient just as before the responsibility split. */
   var popReason by mutableStateOf(PopReason.CANCEL)
      internal set

   fun stackFor(key: TopLevelKey): List<NavKey> = stackViews.getValue(key)

   /** Read owner and top entry NOW, including restored visit identity through value equality. */
   fun isActive(owner: TopLevelKey, key: NavKey): Boolean =
      selectedTopLevel == owner && stackFor(owner).lastOrNull() == key
}

/** Saves each back stack and the selected top-level key independently. */
@Composable
fun rememberNavigationState(): NavigationState {
   val backStacks: Map<TopLevelKey, NavBackStack<NavKey>> = topLevelKeys.associateWith { rememberNavBackStack(it) }
   val selectedTopLevel = rememberNavKey(topLevelKeys.first())
   return remember { NavigationState(backStacks, selectedTopLevel) }
}

/*
 * Didaktik und Lernziele
 *
 * NavigationState stellt Zustand und Abfragen bereit; Navigator besitzt die Regeln
 * für dessen Änderungen. Öffentliche Stack-Abfragen liefern unveränderbare,
 * weiterhin reaktive Ansichten statt Kopien. Die veränderbaren Daten und Setter
 * bleiben modul-intern; dies ist keine zusätzliche Architekturgrenze im UI-Modul.
 * rememberNavigationState verwendet weiterhin rememberNavBackStack. Die Auswahl
 * speichert rememberNavKey direkt als TopLevelKey mit rememberSerializable;
 * die Tab-Reihenfolge bestimmt nur Darstellung und Startseite, nicht die Auswahl.
 * Schlüssel, Besuchsidentität und deren Serialisierung bleiben unverändert.
 * NavigationEntries übernimmt Decorators und Zusammensetzung der Entries;
 * NavigationState selbst bleibt auf Zustand und Abfragen beschränkt.
 */
