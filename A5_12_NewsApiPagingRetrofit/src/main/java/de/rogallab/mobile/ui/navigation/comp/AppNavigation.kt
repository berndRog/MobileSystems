package de.rogallab.mobile.ui.navigation.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.PopReason
import de.rogallab.mobile.ui.navigation.NavigationAnimations
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.ui.navigation.TopLevel
import org.koin.compose.koinInject

@Composable
fun AppNavigation() {

   // Backstack Remote News
   val newsBackStack = rememberNavBackStack(NewsKey)
   // BackStack Local Articles
   val articlesBackStack = rememberNavBackStack(ArticlesKey)
   // TopLevel Navigation
   val selectedTopLevel = rememberSaveable { mutableStateOf(TopLevel.NEWS) }

   var currentPopReason by remember { mutableStateOf(PopReason.CANCEL) }
   val timing = koinInject<AppTiming>()
   val navigationAnimations = remember(timing.animationDuration) { NavigationAnimations(timing.animationDuration) }
   val activity = LocalActivity.current

   // Common Snackbar state for effects rendered by the active adapter.
   val snackbarHostState = remember { SnackbarHostState() }
   // This scope survives destination and tab changes.
   val snackbarController = rememberSnackbarController(snackbarHostState)

   fun backStackFor(owner: TopLevel) = when (owner) {
      TopLevel.NEWS -> newsBackStack
      TopLevel.ARTICLES -> articlesBackStack
   }

   fun providerFor(owner: TopLevel) = appNavEntryProvider(
      owner = owner,
      backStack = backStackFor(owner),
      selectedTopLevel = selectedTopLevel,
      onTopLevelSelected = { selectedTopLevel.value = it },
      onNavigateTo = { origin, from, destination ->
         val stack = backStackFor(origin)
         if (selectedTopLevel.value == origin && stack.lastOrNull() == from) {
            add(destination, stack)
         }
      },
      onNavigateBack = { origin, from, reason ->
         val stack = backStackFor(origin)
         if (selectedTopLevel.value == origin && stack.lastOrNull() == from && stack.size > 1) {
            currentPopReason = reason
            remove(stack)
         }
      },
      snackbarHostState = snackbarHostState,
      onMessage = snackbarController::showMessage,
      onError = snackbarController::showError,
      onConfirmRemove = { message, actionLabel, onAction ->
         snackbarController.showAction(message, actionLabel, onAction)
      },
   )

   // Retain decorators for BOTH tabs, including the currently invisible one.
   val newsEntries = rememberDecoratedNavEntries(
      backStack = newsBackStack,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = providerFor(TopLevel.NEWS),
   )
   val articlesEntries = rememberDecoratedNavEntries(
      backStack = articlesBackStack,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = providerFor(TopLevel.ARTICLES),
   )

   LaunchedEffect(newsBackStack, articlesBackStack) {
      logNavigationOperation("initial news", newsBackStack.lastOrNull(), newsBackStack)
      logNavigationOperation("initial saved", articlesBackStack.lastOrNull(), articlesBackStack)
   }

   NavDisplay(
      modifier = Modifier.fillMaxSize(),
      onBack = {
         val backStack = backStackFor(selectedTopLevel.value)
         currentPopReason = PopReason.CANCEL
         if (backStack.size > 1) remove(backStack)
         else activity?.finish()
      },
      transitionSpec = navigationAnimations.enterTransitionSpec,
      popTransitionSpec = navigationAnimations.popTransitionSpec(currentPopReason),
      predictivePopTransitionSpec = navigationAnimations.predictivePopTransitionSpec,
      entries = if (selectedTopLevel.value == TopLevel.NEWS) newsEntries else articlesEntries,

   )
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt Tab-Auswahl, beide Backstacks und gemeinsame Snackbar-Verwaltung.
 * Beide Stacks behalten ihre SaveableState- und ViewModelStore-Decorators bei Tabwechseln.
 * Der Controller-Scope lebt oberhalb von NavDisplay; aktuelle und wartende Meldungen
 * sind unabhängig vom Adapter. Layout, BottomNavigation, FAB und IME gehören den Adaptern.
 *
 * Der EntryProvider liest Tab und Stack-Ende reaktiv im komponierten Entry.
 * Herkunfts-Tab und vollständiger Key einschließlich Besuchs-ID bestimmen den aktiven Host.
 * Predictive Back ändert den Besitzer erst beim tatsächlichen Pop; Abbruch behält ihn.
 * Vor jedem Pop wird CANCEL gesetzt; ein Gestenabbruch mutiert weder Grund noch Stack.
 * SAVE ist für einen erfolgreichen Save mit Rücknavigation vorgesehen. Die News-App
 * bleibt nach Save offen und erzeugt dabei keinen Pop. Transitionen folgen A5_10.
 *
 * Beim Hostwechsel startet Material 3 den vollständigen Snackbar-Timeout erneut.
 * Diese mögliche Verlängerung wird akzeptiert; State, Queue und Actions bleiben erhalten.
 * Es gibt keine eigene Restzeitberechnung, Nachrichtenqueue oder globale Layoutverwaltung.
 */
