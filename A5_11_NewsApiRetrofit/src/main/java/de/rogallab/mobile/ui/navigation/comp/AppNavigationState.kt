package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import de.rogallab.mobile.ui.navigation.PopReason
import de.rogallab.mobile.ui.navigation.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys

/**
 * Navigation state of the app: one back stack per top-level key and the selected tab.
 * Plain class without Compose UI, Koin or ViewModels, so it can be unit tested directly.
 */
@Stable
class AppNavigationState(
   private val backStacks: Map<TopLevelKey, MutableList<NavKey>>,
   private val selectedIndexState: MutableIntState,
) {
   val selectedTopLevel: TopLevelKey
      get() = topLevelKeys[selectedIndexState.intValue]

   /** Start tab (home): the first top-level key. Back at another root returns here. */
   val startTopLevel: TopLevelKey
      get() = topLevelKeys.first()

   /** Back stack of the selected tab; NavDisplay shows exactly this stack. */
   val backStack: MutableList<NavKey>
      get() = backStacks.getValue(selectedTopLevel)

   /** Reason of the last pop; selects the pop transition. */
   var popReason by mutableStateOf(PopReason.CANCEL)
      private set

   fun stackFor(key: TopLevelKey): List<NavKey> = backStacks.getValue(key)

   /**
    * An entry is active if its owner tab is selected NOW and it is the top of the owner's stack.
    * Both values are read on every call, never captured: callbacks of an outgoing entry
    * (e.g. a late navigation effect after a tab change) are rejected.
    */
   fun isActive(owner: TopLevelKey, key: NavKey): Boolean =
      selectedTopLevel == owner && backStacks.getValue(owner).lastOrNull() == key

   fun selectTab(key: TopLevelKey) {
      selectedIndexState.intValue = topLevelKeys.indexOf(key)
      logNavigationOperation("select tab", key, backStack)
   }

   /** Pushes [destination] onto the owner's stack if [from] is active. Returns true if navigated. */
   fun navigateTo(owner: TopLevelKey, from: NavKey, destination: NavKey): Boolean {
      if (!isActive(owner, from)) return false
      add(destination, backStacks.getValue(owner))
      return true
   }

   /** Pops [from] from the owner's stack if it is active and not the root. Returns true if popped. */
   fun navigateBack(owner: TopLevelKey, from: NavKey, reason: PopReason = PopReason.CANCEL): Boolean {
      val stack = backStacks.getValue(owner)
      if (!isActive(owner, from) || stack.size <= 1) return false
      popReason = reason
      remove(stack)
      return true
   }

   /**
    * System back: pops the visible stack; at the root of another tab it returns to the
    * start tab without clearing any stack. Returns false only at the start tab's root:
    * the caller should finish the activity.
    */
   fun onSystemBack(): Boolean {
      popReason = PopReason.CANCEL
      if (backStack.size > 1) {
         remove(backStack)
         return true
      }
      if (selectedTopLevel != startTopLevel) {
         val from = selectedTopLevel
         selectedIndexState.intValue = topLevelKeys.indexOf(startTopLevel)
         logNavigationOperation("back to start from $from", backStack.lastOrNull(), backStack)
         return true
      }
      return false
   }

   fun logStacks(operation: String) {
      backStacks.forEach { (key, stack) -> logNavigationOperation("$operation $key", stack.lastOrNull(), stack) }
   }
}

/** Creates the state once; back stacks and selected tab survive configuration changes and process death. */
@Composable
fun rememberAppNavigationState(): AppNavigationState {
   val backStacks: Map<TopLevelKey, NavBackStack<NavKey>> = topLevelKeys.associateWith { rememberNavBackStack(it) }
   val selectedIndex: MutableIntState = rememberSaveable { mutableIntStateOf(0) }
   return remember { AppNavigationState(backStacks, selectedIndex) }
}

/*
 * Didaktik und Lernziele
 *
 * State Hoisting: Die Navigationslogik liegt in einer einfachen Klasse, nicht in der
 * Composable. AppNavigation zeigt den Zustand nur an und leitet Ereignisse weiter.
 * rememberAppNavigationState verbindet die Klasse mit dem gespeicherten Zustand
 * (rememberNavBackStack, rememberSaveable); Tests übergeben einfache Listen.
 *
 * Jeder TopLevelKey besitzt einen eigenen Backstack, der mit diesem Key beginnt.
 * Der erste Tab ist die Startseite. Zurück an der Wurzel eines anderen Tabs wechselt
 * zur Startseite, ohne Stacks zu leeren; nur an der Wurzel der Startseite meldet
 * onSystemBack false (Activity beenden). Ein Root wird nie entfernt.
 * Jeder Entry kennt seinen Besitzer-Tab. Navigieren darf nur ein aktiver Entry:
 * Besitzer-Tab aktuell ausgewählt und Entry oben auf dem Besitzer-Stack. Das verhindert
 * Doppelklicks und späte Effekte eines ausgehenden Tabs. Push und Pop verwenden immer
 * den Besitzer-Stack, nie den gerade sichtbaren.
 */