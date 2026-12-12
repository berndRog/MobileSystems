package de.rogallab.mobile.ui.navigation.comp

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
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.navigation.NavigationAnimations
import de.rogallab.mobile.ui.navigation.NavigationState
import org.koin.compose.koinInject

@Composable
fun AppNavDisplay(
   navState: NavigationState,
   onSystemBack: () -> Boolean,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProvider: (NavKey) -> NavEntry<NavKey>,
) {
   val timing = koinInject<AppTiming>()
   val animations = remember(timing.animationDuration) {
      NavigationAnimations(timing.animationDuration)
   }
   val activity = LocalActivity.current

   // Keep both decorators at one permanent composition location.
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
 * Didaktik und Lernziele
 *
 * AppNavDisplay dekoriert und zeigt genau einen Backstack.
 * SaveableState und ViewModelStores gehören zu den Navigationseinträgen.
 * Der Navigator verarbeitet Back; Transitionen verändern keine Fachzustände.
 * Die unveränderbare Stack-Ansicht benötigt einen ausdrücklichen Back-Callback.
 * An der Root-Szene kann Androids reguläre Activity-Back-Verarbeitung greifen;
 * der interne NavDisplay-Back-Handler benötigt eine Vorgängerszene.
 */
