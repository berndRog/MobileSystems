package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.ui.navigation.comp.add
import de.rogallab.mobile.ui.navigation.comp.logNavigationOperation
import de.rogallab.mobile.ui.navigation.comp.remove

/** Applies navigation rules to state; never performs feature actions or persistence. */
class Navigator(
   private val navigationState: NavigationState,
) {
   fun selectTab(key: TopLevelKey) {
      navigationState.selectedIndexState.intValue = topLevelKeys.indexOf(key)
      logNavigationOperation("select tab", key, navigationState.backStack)
   }

   /** Pushes [destination] onto the owner's stack if [from] is active. Returns true if navigated. */
   fun navigateTo(owner: TopLevelKey, from: NavKey, destination: NavKey): Boolean {
      if (!navigationState.isActive(owner, from)) return false
      add(destination, navigationState.backStacks.getValue(owner))
      return true
   }

   /** Pops [from] from the owner's stack if it is active and not the root. Returns true if popped. */
   fun navigateBack(owner: TopLevelKey, from: NavKey, reason: PopReason = PopReason.CANCEL): Boolean {
      val stack = navigationState.backStacks.getValue(owner)
      if (!navigationState.isActive(owner, from) || stack.size <= 1) return false
      navigationState.popReason = reason
      remove(stack)
      return true
   }

   /**
    * System back: pops the visible stack; at the root of another tab it returns to the
    * start tab without clearing any stack. Returns false only at the start tab's root:
    * the caller should finish the activity.
    */
   fun onSystemBack(): Boolean {
      navigationState.popReason = PopReason.CANCEL
      if (navigationState.backStack.size > 1) {
         remove(navigationState.backStacks.getValue(navigationState.selectedTopLevel))
         return true
      }
      if (navigationState.selectedTopLevel != navigationState.startTopLevel) {
         val from = navigationState.selectedTopLevel
         navigationState.selectedIndexState.intValue = topLevelKeys.indexOf(navigationState.startTopLevel)
         logNavigationOperation("back to start from $from", navigationState.backStack.lastOrNull(), navigationState.backStack)
         return true
      }
      return false
   }

   fun logStacks(operation: String) {
      navigationState.backStacks.forEach { (key, stack) -> logNavigationOperation("$operation $key", stack.lastOrNull(), stack) }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Navigator verarbeitet Navigationswünsche und verändert NavigationState.
 * Besitzer und auslösender Key werden beim Callback-Aufruf geprüft; verdeckte
 * Einträge, fremde Stacks und veraltete Besuche dürfen nicht navigieren.
 * BackStackOperations erhält Root-Schutz und Logging. Der PopReason beschreibt
 * nur die Darstellung: SAVE nach akzeptierter fachlicher Rücknavigation,
 * CANCEL bei Zurück. News-Save bleibt weiterhin ohne Pop offen.
 * System-Zurück kehrt von einer anderen Tab-Wurzel zum erhaltenen Start-Stack
 * zurück; nur dessen Wurzel liefert false für Activity.finish().
 * Initialzustand und Operationen werden hier mit demselben Logger protokolliert.
 * Anders als im Android-Rezept gibt es keine neuen Reselect-Ereignisse.
 */
