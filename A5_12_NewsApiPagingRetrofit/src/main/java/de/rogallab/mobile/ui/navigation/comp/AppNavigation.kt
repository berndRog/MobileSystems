package de.rogallab.mobile.ui.navigation.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey

@Composable
fun AppNavigation(
   newsBackStack: NavBackStack<NavKey> = rememberNavBackStack(NewsKey),
   articlesBackStack: NavBackStack<NavKey> = rememberNavBackStack(ArticlesKey),
   selectedTabState: MutableIntState = rememberSaveable { mutableIntStateOf(0) },
) {
   val activity = LocalActivity.current
   // The default arguments own saveable state; tests can supply isolated stacks.
   val snackbarHostState = remember { SnackbarHostState() }
   // This scope survives destination and tab changes.
   val snackbarController = rememberSnackbarController(snackbarHostState)


   val appEntryProvider = appNavEntryProvider(
      newsBackStack = newsBackStack,
      articlesBackStack = articlesBackStack,
      selectedTabState = selectedTabState,
      onTabSelected = { selectedTabState.intValue = it },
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
      entryProvider = appEntryProvider,
   )
   val articlesEntries = rememberDecoratedNavEntries(
      backStack = articlesBackStack,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = appEntryProvider,
   )

   NavDisplay(
      modifier = Modifier.fillMaxSize(),
      entries = if (selectedTabState.intValue == 0) newsEntries else articlesEntries,
      onBack = {
         val backStack = if (selectedTabState.intValue == 0) newsBackStack else articlesBackStack
         if (backStack.size > 1) backStack.removeLastOrNull()
         else activity?.finish()
      },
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
 * Navigation 3 verwendet weiterhin seine Standardtransitionen und dieselbe Back-Regel.
 *
 * Beim Hostwechsel startet Material 3 den vollständigen Snackbar-Timeout erneut.
 * Diese mögliche Verlängerung wird akzeptiert; State, Queue und Actions bleiben erhalten.
 * Es gibt keine eigene Restzeitberechnung, Nachrichtenqueue oder globale Layoutverwaltung.
 */
