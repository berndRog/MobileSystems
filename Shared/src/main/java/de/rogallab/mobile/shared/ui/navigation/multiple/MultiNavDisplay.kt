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

/**
 * Zeigt die dekorierten Entries der Multiple-Backstack-Navigation an.
 * @param entryProviderFor Liefert pro Owner den EntryProvider,
 *    auch für inaktive Backstacks.
 * @param onSystemBack Verarbeitet System Back. Bei `false` versucht
 *    das Display, die aktuelle Activity zu beenden.
 */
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
 * MultiNavDisplay verbindet die dekorierten Entries mit den Übergängen
 * von Navigation 3. Die Auswahl und die Backstacks bleiben auch während
 * der Vorschau einer Predictive-Back-Geste im Navigationszustand.
 * Erst der Back-Callback verarbeitet die abgeschlossene Geste.
 */
