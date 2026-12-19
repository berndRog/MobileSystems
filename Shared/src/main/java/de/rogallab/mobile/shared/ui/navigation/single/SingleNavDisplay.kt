package de.rogallab.mobile.shared.ui.navigation.single

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.shared.ui.navigation.NavigationAnimations

/**
 * Zeigt einen Backstack mit Decorators für Saveable State und ViewModelStore.
 * @param onSystemBack Verarbeitet System Back. Bei `false` versucht
 *    das Display, die aktuelle Activity zu beenden.
 */
@Composable
fun SingleNavDisplay(
   navState: SingleNavigationState,
   onSystemBack: () -> Boolean,
   animationDuration: Int,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProvider: (NavKey) -> NavEntry<NavKey>,
) {
   val animations = remember(animationDuration) {
      NavigationAnimations(animationDuration)
   }
   val activity = LocalActivity.current

   // Beide Decorators bleiben bei jedem Entry-Wechsel an derselben
   // Stelle der Composition.
   NavDisplay(
      backStack = navState.backStack,
      modifier = modifier,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = entryProvider,
      onBack = {
         if (!onSystemBack()) activity?.finish()
      },
      transitionSpec = animations.enterTransitionSpec,
      popTransitionSpec = animations.popTransitionSpec(navState.popReason),
      predictivePopTransitionSpec = animations.predictivePopTransitionSpec,
   )
}

/*
 * Didaktik
 * Ein Decorator gibt jedem Entry, was er für seine Lebensdauer braucht.
 * Der SingleNavigator führt Back aus.
 *
 * Am Root braucht NavDisplay eine Szene davor. Dort gibt es keine. Deshalb
 * übernimmt Android das Back und beendet die Activity.
 *
 * Lernziele
 * - Sie können erklären, was ein Decorator zum Entry beiträgt.
 * - Sie können Back am Root vom Back innerhalb der App unterscheiden.
 */
