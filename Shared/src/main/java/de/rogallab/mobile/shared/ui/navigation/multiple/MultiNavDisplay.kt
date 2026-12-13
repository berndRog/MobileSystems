package de.rogallab.mobile.shared.ui.navigation.multiple

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.shared.ui.navigation.NavigationAnimations

// Owner-gebundene Entries anzeigen; Navigationsoperationen bleiben hinter dem Back-Callback.
@Composable
fun MultiNavDisplay(
   navState: MultiNavigationState,
   onSystemBack: () -> Boolean,
   animationDuration: Int,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProviderFor: (owner: TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
) {
   val navigationAnimations = remember(animationDuration) {
      NavigationAnimations(animationDuration)
   }
   val activity = LocalActivity.current
   val entries = navState.toDecoratedEntries(entryProviderFor)

   NavDisplay(
      modifier = modifier,
      entries = entries,
      onBack = { if (!onSystemBack()) activity?.finish() },
      transitionSpec = navigationAnimations.enterTransitionSpec,
      popTransitionSpec = navigationAnimations.popTransitionSpec(navState.popReason),
      predictivePopTransitionSpec = navigationAnimations.predictivePopTransitionSpec,
   )
}

/*
 * Didaktik und Lernziele
 *
 * MultiNavDisplay zeigt die von NavigationEntries erzeugten Entries an.
 * Die Extension MultiNavigationState.toDecoratedEntries erhält Decorators je Stack,
 * Besitzer-Zuordnung und Start-Stack-Präfix für System Back und Predictive Back.
 * Die App übergibt die Animationsdauer; hier verbleiben Transitionen und Back.
 * MultiNavigator führt die Back-Operation aus; nur false an der Start-Wurzel beendet
 * die Activity. Fachliche Aktionen und Stack-Mutationen gehören nicht hierher.
 */
