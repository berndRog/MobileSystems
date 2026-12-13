package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import de.rogallab.mobile.ui.navigation.CarListKey
import de.rogallab.mobile.ui.navigation.CarsTopLevel
import de.rogallab.mobile.ui.navigation.ITopLevelNavItem
import de.rogallab.mobile.ui.navigation.PeopleTopLevel
import de.rogallab.mobile.ui.navigation.PersonListKey
import de.rogallab.mobile.ui.navigation.TDrivesKey
import de.rogallab.mobile.ui.navigation.TDrivesTopLevel
import de.rogallab.mobile.ui.navigation.topLevelNavItems

// Erzeugt den speicherbaren NavigationState für die drei Top-Level-Bereiche.
//
// Jedes Top-Level-Element erhält einen eigenen Standard-Backstack von Navigation 3.
// rememberNavBackStack erhält die Keys bei Konfigurationsänderungen und
// Prozessneustart, da alle NavigationKeys NavKey implementieren und
// serialisierbar sind.
@Composable
fun rememberAppNavigationState(): AppNavigationState {
   // Erzeugt einen unabhängigen Standard-Navigation-3-Backstack je
   // Top-Level-Bereich. Explizite Variablen machen die drei Backstacks im Debugger
   // leicht prüfbar und das Beispiel für Studierende verständlich.
   val personBackStack: NavBackStack<NavKey> =
      rememberNavBackStack(PersonListKey)
   val carBackStack: NavBackStack<NavKey> =
      rememberNavBackStack(CarListKey)
   val testDriveBackStack: NavBackStack<NavKey> =
      rememberNavBackStack(TDrivesKey)

   // Der gewählte Index ist als einfacher Int-Wert speicherbar.
   // Index 0 steht für People, den Startbereich der Anwendung.
   val selectedTopLevelIndexState = rememberSaveable {
      mutableStateOf(0)
   }

   // Die Map verbindet die UI-Metadaten jedes NavigationBar-Elements mit dem
   // Standard-Backstack des jeweiligen Bereichs.
   val backStacks: Map<ITopLevelNavItem, NavBackStack<NavKey>> = remember(
      personBackStack,
      carBackStack,
      testDriveBackStack,
   ) {
      linkedMapOf(
         PeopleTopLevel to personBackStack,
         CarsTopLevel to carBackStack,
         TDrivesTopLevel to testDriveBackStack,
      )
   }

   return remember(
      selectedTopLevelIndexState,
      backStacks,
   ) {
      AppNavigationState(
         startTopLevelNavItem = PeopleTopLevel,
         navItems = topLevelNavItems,
         selectedTopLevelIndexState = selectedTopLevelIndexState,
         backStacks = backStacks,
      )
   }
}

// Hält den NavigationState, führt aber keine Navigationsoperationen aus.
//
// Nur AppNavigator verändert das gewählte Top-Level-Element oder
// einen Backstack. Diese Trennung macht Zustand und Operationen explizit.
class AppNavigationState(
   val startTopLevelNavItem: ITopLevelNavItem,
   val navItems: List<ITopLevelNavItem>,
   private val selectedTopLevelIndexState: MutableState<Int>,
   val backStacks: Map<ITopLevelNavItem, NavBackStack<NavKey>>,
) {
   var currentTopLevelNavItem: ITopLevelNavItem
      get() = navItems[selectedTopLevelIndexState.value]
      set(topLevelNavItem) {
         val selectedIndex = navItems.indexOf(topLevelNavItem)
         require(selectedIndex >= 0) {
            "The selected top-level item must be contained in navItems."
         }
         selectedTopLevelIndexState.value = selectedIndex
      }

   // Liefert den Backstack eines bestimmten Top-Level-Elements.
   fun backStackFor(
      topLevelNavItem: ITopLevelNavItem,
   ): NavBackStack<NavKey> =
      backStacks.getValue(topLevelNavItem)

   // Liefert den Backstack des aktuell gewählten Bereichs.
   fun currentBackStack(): NavBackStack<NavKey> =
      backStackFor(currentTopLevelNavItem)

   // Dekoriert jeden Backstack unabhängig.
   //
   // Inaktive Bereiche werden nicht angezeigt, ihre dekorierten Entries bleiben jedoch
   // erhalten. Dadurch bleiben rememberSaveable-Werte und Entry-spezifische
   // ViewModels beim Wechsel zwischen BottomNavigation-Bereichen erhalten.
   @Composable
   fun toDecoratedEntries(
      entryProvider: (NavKey) -> NavEntry<NavKey>,
   ): List<NavEntry<NavKey>> {
      val decoratedEntriesByTopLevel =
         backStacks.mapValues { (_, backStack) ->
            rememberDecoratedNavEntries(
               backStack = backStack,
               entryDecorators = listOf(
                  rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                  rememberViewModelStoreNavEntryDecorator<NavKey>(),
               ),
               entryProvider = entryProvider,
            )
         }

      val startEntries =
         decoratedEntriesByTopLevel[startTopLevelNavItem].orEmpty()

      // People ist immer der erste Backstack in der zusammengeführten Entry-Liste.
      // Dies setzt das Muster „Exit through Home“ der offiziellen
      // Navigation-3-Beispiel für Multiple Backstacks.
      return if (currentTopLevelNavItem == startTopLevelNavItem) {
         startEntries
      }
      else {
         startEntries +
            decoratedEntriesByTopLevel[currentTopLevelNavItem].orEmpty()
      }
   }
}

// Lernziele und didaktische Einordnung
// ------------------------------------
// - rememberNavBackStack() erzeugt je Hauptbereich einen standardmäßigen,
//   speicherbaren Navigation-3-Back-Stack.
// - AppNavigationState hält ausschließlich Zustand und verändert ihn nicht
//   selbst; Navigationsoperationen liegen im AppNavigator.
// - Der ausgewählte Hauptbereich wird getrennt von den drei Back Stacks
//   gespeichert.
// - Die Decorators erhalten Compose-Zustand und entry-spezifische ViewModels
//   auch dann, wenn ein Hauptbereich momentan nicht sichtbar ist.
