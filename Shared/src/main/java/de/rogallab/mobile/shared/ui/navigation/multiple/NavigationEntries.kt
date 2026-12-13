package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

// Alle Backstacks dekorieren, bevor die anzuzeigenden Entries gewählt werden.
@Composable
fun MultiNavigationState.toDecoratedEntries(
   entryProviderFor: (TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
   // Für JEDEN Backstack unabhängigen Saveable-State und ViewModelStores erhalten, auch im verdeckten Zustand.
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

   // Der Start-Backstack bleibt einschließlich seiner Detail-Entries unterhalb des gewählten Backstacks.
   // Dies liefert auch die vorherige Szene für Predictive Back am Root Entry eines anderen Tabs.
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
