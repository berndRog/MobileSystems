package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.domain.utilities.AppLogger
import de.rogallab.mobile.ui.navigation.comp.AppNavigationState

private const val TAG = "<-AppNavigator"

// Führt alle Navigationsoperationen durch Änderung von AppNavigationState aus.
//
// Die Klasse enthält weder Compose-Code noch ein Android-ViewModel. Sie wird
// mit remember() neben dem NavigationState erzeugt und protokolliert jede Operation, damit der
// die drei unabhängigen Backstacks in Logcat verfolgt werden können.
class AppNavigator(
   private val navigationState: AppNavigationState,
) {
   init {
      logNavigationOperation(
         operation = "initial",
         destination = navigationState.currentBackStack().lastOrNull(),
      )
   }

   // Wechselt den sichtbaren Top-Level-Bereich, ohne seinen Backstack zu leeren.
   fun switchTopLevel(
      topLevelNavItem: ITopLevelNavItem,
   ) {
      if (topLevelNavItem == navigationState.currentTopLevelNavItem) {
         logNavigationOperation(
            operation = "switch ignored - already selected",
            destination = topLevelNavItem.navKey,
         )
         return
      }

      navigationState.currentTopLevelNavItem = topLevelNavItem

      logNavigationOperation(
         operation = "switch top-level",
         destination = topLevelNavItem.navKey,
      )
   }

   // Fügt dem Backstack des gewählten Top-Level-Bereichs eine Destination hinzu.
   fun push(destination: NavKey) {
      navigationState.currentBackStack().add(destination)

      logNavigationOperation(
         operation = "push",
         destination = destination,
      )
   }

   // Entfernt die aktuelle Destination aus dem gewählten Backstack.
   //
   // Am Root Entry von Cars oder TestDrives führt Back zu People zurück. Am
   // Root Entry von People bleibt der NavigationState unverändert.
   fun pop() {
      val currentBackStack = navigationState.currentBackStack()

      if (currentBackStack.size > 1) {
         val removedDestination = currentBackStack.removeLastOrNull()

         logNavigationOperation(
            operation = "pop",
            destination = removedDestination,
         )
      }
      else if (
         navigationState.currentTopLevelNavItem !=
         navigationState.startTopLevelNavItem
      ) {
         val previousTopLevelNavItem =
            navigationState.currentTopLevelNavItem

         navigationState.currentTopLevelNavItem =
            navigationState.startTopLevelNavItem

         logNavigationOperation(
            operation = "pop to start section",
            destination = previousTopLevelNavItem.navKey,
         )
      }
      else {
         logNavigationOperation(
            operation = "pop ignored - app root remains",
            destination = currentBackStack.lastOrNull(),
         )
      }
   }

   // Protokolliert nach jeder Operation den aktuellen Bereich und alle drei Backstacks.
   // Diese Methode verändert den NavigationState niemals.
   private fun logNavigationOperation(
      operation: String,
      destination: NavKey?,
   ) {
      val destinationText = destination?.toString() ?: "none"

      val stacksText = navigationState.navItems.joinToString(
         separator = " | ",
      ) { topLevelNavItem ->
         val selectionMarker =
            if (topLevelNavItem == navigationState.currentTopLevelNavItem) {
               ">>>"
            }
            else {
               "   "
            }

         val backStackText = navigationState
            .backStackFor(topLevelNavItem)
            .joinToString(
               separator = " -> ",
               prefix = "[",
               postfix = "]",
            )

         "$selectionMarker ${topLevelNavItem.logLabel}=$backStackText"
      }

      AppLogger.debug(
         tag = TAG,
         message = "$operation: $destinationText | $stacksText",
      )
   }
}

// Lernziele und didaktische Einordnung
// ------------------------------------
// - switchTopLevel(), push() und pop() bilden die Navigationsoperationen
//   ausdrücklich ab, ohne ein eigenes Navigation-ViewModel einzuführen.
// - Jede Operation verändert nur den ausgewählten Back Stack oder den
//   ausgewählten Hauptbereich.
// - Die Log-Ausgabe zeigt nach jeder Operation alle drei Back Stacks und
//   markiert den momentan sichtbaren Hauptbereich mit >>>.
// - People ist das Startziel; Cars und TestDrives führen bei Back auf
//   ihrer Wurzel zunächst zu People zurück.
