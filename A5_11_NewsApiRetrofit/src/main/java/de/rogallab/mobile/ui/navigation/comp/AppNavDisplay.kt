package de.rogallab.mobile.ui.navigation.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.ui.navigation.NavigationAnimations
import de.rogallab.mobile.ui.navigation.NavigationState
import de.rogallab.mobile.ui.navigation.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import org.koin.compose.koinInject

/**
 * Tab navigation technique: one permanently decorated entry list per top-level key.
 * [entryProviderFor] is called once per tab; its owner is the tab whose stack holds the entry.
 * Contains no app-specific destinations.
 */
@Composable
fun AppNavDisplay(
   navState: NavigationState,
   onSystemBack: () -> Boolean,
   modifier: Modifier = Modifier.fillMaxSize(),
   entryProviderFor: (owner: TopLevelKey) -> (NavKey) -> NavEntry<NavKey>,
) {
   val timing = koinInject<AppTiming>()
   val navigationAnimations = remember(timing.animationDuration) { NavigationAnimations(timing.animationDuration) }
   val activity = LocalActivity.current

   // Keep saveable state and ViewModelStores for EVERY stack, even while hidden.
   val entriesByTab = topLevelKeys.associateWith { owner ->
      rememberDecoratedNavEntries(
         backStack = navState.stackFor(owner),
         entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberViewModelStoreNavEntryDecorator<NavKey>(),
         ),
         entryProvider = entryProviderFor(owner),
      )
   }

   // The start tab stays below every other tab: Back at their root (also predictive Back)
   // reveals the start tab as the previous scene.
   val start = navState.startTopLevel
   val selected = navState.selectedTopLevel
   val entries =
      if (selected == start) entriesByTab.getValue(start)
      else entriesByTab.getValue(start) + entriesByTab.getValue(selected)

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
 * AppNavDisplay kapselt die Navigationstechnik: dekorierte Entries je Tab,
 * Anzeige des gewählten Tabs, System-Zurück und Transitionen (A5_10).
 * Jeder Backstack behält dauerhaft seine SaveableState- und ViewModelStore-
 * Decorators. Scrollposition (auch mit Paging) und Entry-ViewModels bleiben
 * deshalb bei Tabwechseln erhalten; nur die Keys aufzubewahren genügt dafür nicht.
 * Der Besitzer-Tab wird über den Stack gebunden, auch nach Wiederherstellung.
 * Die Startseite (erster Tab) liegt unter jedem anderen Tab. Zurück an dessen Wurzel
 * zeigt sie als vorherige Szene, auch bei Predictive Back.
 * Die Back-Operation wird als Callback an Navigator weitergereicht.
 * Die getrennten Decorators und die Entry-Zusammensetzung bleiben hier erhalten.
 */
