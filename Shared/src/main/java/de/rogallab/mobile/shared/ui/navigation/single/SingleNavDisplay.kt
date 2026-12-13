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

   // Beide Decorators an einem dauerhaften Composition-Ort halten.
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
 * SingleNavDisplay dekoriert und zeigt genau einen Backstack.
 * SaveableState und ViewModelStores gehören zu den Navigationseinträgen.
 * Der SingleNavigator verarbeitet Back; Transitionen verändern keine Fachzustände.
 * Die unveränderbare Stack-Ansicht benötigt einen ausdrücklichen Back-Callback.
 * An der Root-Szene kann Androids reguläre Activity-Back-Verarbeitung greifen;
 * der interne NavDisplay-Back-Handler benötigt eine Vorgängerszene.
 */
