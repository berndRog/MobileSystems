package de.rogallab.mobile.ui.navigation.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.navigation.NavigationAnimations
import de.rogallab.mobile.ui.navigation.NavigationState
import de.rogallab.mobile.ui.navigation.TopLevelKey
import de.rogallab.mobile.ui.navigation.toDecoratedEntries
import org.koin.compose.koinInject

// Display owner-bound entries; navigation operations remain behind the Back callback.
@Composable
fun AppNavDisplay(
   navState: NavigationState,
   onSystemBack: () -> Boolean,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProviderFor: (owner: TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
) {
   val timing = koinInject<AppTiming>()
   val navigationAnimations = remember(timing.animationDuration) {
      NavigationAnimations(timing.animationDuration)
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
 * AppNavDisplay zeigt die von NavigationEntries erzeugten Entries an.
 * Die Extension NavigationState.toDecoratedEntries erhält Decorators je Stack,
 * Besitzer-Zuordnung und Start-Stack-Präfix für System Back und Predictive Back.
 * Hier verbleiben AppTiming, Transitionen, PopReason und der System-Back-Callback.
 * Navigator führt die Back-Operation aus; nur false an der Start-Wurzel beendet
 * die Activity. Fachliche Aktionen und Stack-Mutationen gehören nicht hierher.
 */
