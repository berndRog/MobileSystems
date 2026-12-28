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

/**
 * Hält die Tab-Auswahl und einen eigenen Backstack je konfigurierter
 * Top-Level-Destination. Die öffentlichen Stack-Ansichten sind schreibgeschützt
 * und spiegeln Änderungen am jeweiligen Backstack.
 */
@Stable
class MultiNavigationState internal constructor(
   topLevelKeys: List<TopLevelKey>,
   internal val backStacks: Map<TopLevelKey, MutableList<NavKey>>,
   internal val selectedTopLevelState: MutableState<TopLevelKey>,
) {
   val topLevelKeys: List<TopLevelKey> =
      Collections.unmodifiableList(topLevelKeys.toList())

   private val _stackViews: Map<TopLevelKey, List<NavKey>> =
      backStacks.mapValues { (_, stack) -> Collections.unmodifiableList(stack) }

   val selectedTopLevel: TopLevelKey
      get() = selectedTopLevelState.value

   val startTopLevel: TopLevelKey
      get() = topLevelKeys.first()

   val backStack: List<NavKey>
      get() = stackFor(selectedTopLevel)

   var popReason by mutableStateOf(PopReason.CANCEL)
      internal set

   /**
    * Liefert die reaktive, schreibgeschützte Ansicht
    * für einen konfigurierten Key.
    * @throws NoSuchElementException Falls der Key zu keinem
    *    konfigurierten Backstack gehört.
    */
   fun stackFor(key: TopLevelKey): List<NavKey> = _stackViews.getValue(key)

   /**
    * Liefert `true`, wenn [owner] ausgewählt ist und [key] dem obersten
    * NavKey entspricht. Die Wertgleichheit des Keys entscheidet.
    * Andere Visits derselben Entität können andere Keys haben.
    */
   fun isActive(
      owner: TopLevelKey,
      key: NavKey,
   ): Boolean =
      selectedTopLevel == owner && stackFor(owner).lastOrNull() == key
}

/**
 * Erzeugt einen stabilen Navigationszustand mit Saveable State für die Auswahl
 * und für jeden Backstack.
 * @param topLevelKeys Geordnete, statische Konfiguration.
 *    Der erste Key ist die Startdestination.
 * @throws IllegalArgumentException Bei leerer Liste, doppelten Keys
 *    oder geänderter Konfiguration.
 */
@Composable
fun rememberMultiNavigationState(
   topLevelKeys: List<TopLevelKey>,
): MultiNavigationState {
   require(topLevelKeys.isNotEmpty()) { "Configure at least one top-level destination." }
   require(topLevelKeys.distinct().size == topLevelKeys.size) { "Top-level keys must be distinct." }
   val configuredKeys = remember { topLevelKeys.toList() }
   require(configuredKeys == topLevelKeys) { "Top-level configuration must remain static." }

   // Eine feste Aufrufreihenfolge ordnet jeder Destination ihren
   // gespeicherten Backstack zu.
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
 * Didaktik
 * Die Auswahl des Tabs und die Historien hängen nicht voneinander ab.
 * rememberNavBackStack speichert jede Historie, rememberNavKey die Auswahl.
 *
 * Die Factory speichert den PopReason nicht. Nach einer Wiederherstellung
 * beginnt er deshalb wieder mit CANCEL.
 *
 * Lernziele
 * - Sie können Tab-Auswahl und Backstacks getrennt speichern.
 */
