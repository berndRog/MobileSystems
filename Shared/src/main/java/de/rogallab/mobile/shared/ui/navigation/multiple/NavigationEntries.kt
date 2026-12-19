package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/**
 * Erzeugt dekorierte Entries für alle konfigurierten Backstacks. Jeder
 * Backstack erhält eigene Decorators für Saveable State und ViewModelStore.
 * @param entryProviderFor Liefert den EntryProvider für den jeweiligen Owner.
 * @return Entries des Start-Backstacks, bei abweichender Auswahl gefolgt
 *    von den Entries des ausgewählten Backstacks.
 */
@Composable
fun MultiNavigationState.toDecoratedEntries(
   entryProviderFor: (TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
   // Die feste Reihenfolge der Owner hält die Positionen der Decorators
   // in der Composition stabil.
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

   // Der vollständige Start-Backstack liegt unter dem ausgewählten Backstack.
   // So findet Predictive Back am Root Entry eines anderen
   // Tabs die vorherige Szene.
   val start = startTopLevel
   val selected = selectedTopLevel
   return if (selected == start) entriesByTab.getValue(start)
   else entriesByTab.getValue(start) + entriesByTab.getValue(selected)
}

/*
 * Didaktik
 * Saveable State und ViewModelStore haben verschiedene Aufgaben.
 *
 * Gespeicherte Werte füllen nach einer State Restoration einen neuen Entry.
 * Der Store hält das ViewModel des laufenden Visits, auch beim Tabwechsel.
 * Ein Pop kann den Store freigeben. Ein neuer Visit bekommt einen eigenen
 * Store.
 *
 * Lernziele
 * - Sie können Saveable State und ViewModelStore unterscheiden.
 * - Sie können die Lebensdauer eines ViewModels einem Visit zuordnen.
 */
