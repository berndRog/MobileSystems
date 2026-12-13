package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.add
import de.rogallab.mobile.shared.ui.navigation.remove
import de.rogallab.mobile.shared.ui.navigation.logNavigationOperation

// Navigationsregeln auf den State anwenden, ohne fachliche Aktionen oder Persistenz auszuführen.
class MultiNavigator(
   private val navigationState: MultiNavigationState,
) {
   fun selectTab(key: TopLevelKey) {
      // Beim Destinationswechsel jeden Backstack erhalten, auch bei erneuter Auswahl.
      navigationState.selectedTopLevelState.value = key
      logNavigationOperation("select tab", key, navigationState.backStack)
   }

   fun navigateTo(
      owner: TopLevelKey,
      from: NavKey,
      destination: NavKey,
   ): Boolean {
      // Callbacks verdeckter Entries, inaktiver Owner oder älterer Besuche ignorieren.
      if (!navigationState.isActive(owner = owner, key = from)) return false
      add(
         destination = destination,
         backStack = navigationState.backStacks.getValue(owner),
      )
      return true
   }

   fun navigateBack(
      owner: TopLevelKey,
      from: NavKey,
      reason: PopReason = PopReason.CANCEL,
   ): Boolean {
      val stack = navigationState.backStacks.getValue(owner)

      // Nur der aktive Besuch darf sich schließen; der Root Entry muss erhalten bleiben.
      if (!navigationState.isActive(owner = owner, key = from) || stack.size <= 1) return false

      // Den Darstellungsgrund erst nach Annahme des angeforderten Pops ändern.
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   fun onSystemBack(): Boolean {
      // System Back behält sein bisheriges CANCEL-Verhalten, auch am Start-Root.
      navigationState.popReason = PopReason.CANCEL

      // Zuerst den gewählten Backstack poppen, bevor eine Rückkehr zum Start-Tab geprüft wird.
      if (navigationState.backStack.size > 1) {
         remove(navigationState.backStacks.getValue(navigationState.selectedTopLevel))
         return true
      }

      // Am Root Entry eines anderen Tabs zum Start-Tab zurückkehren, ohne Verlauf zu löschen.
      if (navigationState.selectedTopLevel != navigationState.startTopLevel) {
         val from = navigationState.selectedTopLevel
         navigationState.selectedTopLevelState.value = navigationState.startTopLevel
         logNavigationOperation(
            "back to start from $from",
            navigationState.backStack.lastOrNull(),
            navigationState.backStack,
         )
         return true
      }

      // Am Root Entry des Start-Tabs das Beenden der Activity dem Aufrufer überlassen.
      return false
   }

   fun logStacks(operation: String) {
      navigationState.backStacks.forEach { (key, stack) ->
         logNavigationOperation("$operation $key", stack.lastOrNull(), stack)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * MultiNavigator verarbeitet Navigationswünsche und verändert MultiNavigationState.
 * Besitzer und auslösender Key werden beim Callback-Aufruf geprüft; verdeckte
 * Einträge, fremde Stacks und veraltete Besuche dürfen nicht navigieren.
 * BackStackOperations erhält Root-Schutz und Logging. Der PopReason beschreibt
 * nur die Darstellung: SAVE nach akzeptierter fachlicher Rücknavigation,
 * CANCEL bei Zurück. Ein Pop folgt ausschließlich einem Navigationswunsch.
 * System-Zurück kehrt von einer anderen Tab-Wurzel zum erhaltenen Start-Stack
 * zurück; nur dessen Wurzel liefert false für Activity.finish().
 * Initialzustand und Operationen werden hier mit demselben Logger protokolliert.
 * Die Wiederwahl eines Tabs erhält dessen Historie und den PopReason.
 */
