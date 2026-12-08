package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.navigation.NavigationAnimations
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PopReason
import org.koin.compose.koinInject

private const val TAG = "<-AppNavigation"

/**
 * Owns the saveable back stack and the single Snackbar host above all destinations.
 * Feature adapters request host actions through callbacks; NavEntry decorators
 * preserve entry state and supply a separate ViewModelStore for each entry.
 */
@Composable
fun AppNavigation(
   timing: AppTiming = koinInject()
) {

   val navigationAnimations = remember(timing.animationDuration) {
      NavigationAnimations(timing.animationDuration)
   }
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(TAG, "Composition #${nComp.intValue++}") }

   // Creates the standard saveable Navigation 3 back stack.
   val backStack = rememberNavBackStack(PeopleKey)

   // One SnackbarHostState and one visible host are shared by all destinations.
   val snackbarHostState = remember { SnackbarHostState() }
   // The controller and its CoroutineScope live above NavDisplay. Therefore a
   // Snackbar started by one destination can remain active after navigation.
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   // Selects the visible remove animation for Save or Cancel.
   var currentPopReason by remember { mutableStateOf(PopReason.Cancel) }

   val navEntryProvider = appNavEntryProvider(
      backStack = backStack,
      onMessage = snackbarController::showMessage,
      onError = snackbarController::showError,
      onConfirmRemove = { message, actionLabel, onAction ->
         snackbarController.showAction(message, actionLabel, onAction)
      },
      onNavigateBack = { reason ->
         currentPopReason = reason
         remove(backStack)
      },
      onNavigateTo = { destination -> add(destination, backStack) },
   )

   val snackbarBottomPadding = calculateSnackbarBottomPadding(
      showListFab = backStack.lastOrNull() is PeopleKey,
   )

   // Logs the initial or restored back stack.
   LaunchedEffect(backStack) {
      logNavigationOperation("initial", backStack.lastOrNull(), backStack)
   }

   Scaffold(
      modifier = Modifier.fillMaxSize(),
      snackbarHost = {
         SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.padding(bottom = snackbarBottomPadding),
         )
      },
   ) { innerPadding ->
      NavDisplay(
         modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding),
         backStack = backStack,

         // Fallback for unhandled Back: remove the top destination with Cancel animation.
         // The editor's NavigationBackHandler normally routes Back through its Cancel intent.
         onBack = {
            currentPopReason = PopReason.Cancel
            remove(backStack)
         },

         // Preserves saveable Compose state and ViewModels per NavEntry.
         entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(
               rememberSaveableStateHolder()
            ),
            rememberViewModelStoreNavEntryDecorator(),
         ),

         // Direction and the completed Save/Cancel reason select the visual transition.
         transitionSpec = navigationAnimations.enterTransitionSpec,
         popTransitionSpec =
            navigationAnimations.popTransitionSpec(currentPopReason),
         predictivePopTransitionSpec =
            navigationAnimations.predictivePopTransitionSpec,

         entryProvider = navEntryProvider,
      )
   }
}

/** Leave room for either the list FAB or the IME, without counting system insets twice. */
@Composable
private fun calculateSnackbarBottomPadding(showListFab: Boolean): Dp {
   val listFabSnackbarClearance = 88.dp // 56 dp FAB + 16 dp edge + 16 dp gap

   // Scaffold already keeps the snackbar above the system bar. Add the larger
   // of the remaining IME height and the clearance required for the list FAB.
   val density = LocalDensity.current
   val systemBarBottom = ScaffoldDefaults.contentWindowInsets.getBottom(density)
   val imeBottom = WindowInsets.ime.getBottom(density)
   val fabClearance = with(density) {
      if (showListFab) listFabSnackbarClearance.roundToPx() else 0
   }
   return with(density) {
      maxOf((imeBottom - systemBarBottom).coerceAtLeast(0), fabClearance).toDp()
   }
}

/*
 * Didaktik und Lernziele
 *
 * Das einzige Scaffold liegt hier. Sein innerPadding wird einmal angewendet
 * und konsumiert; Adapter verwenden Columns und keine zusätzlichen System-Inset-Paddings.
 * AppNavigation hält den Backstack und den einzigen SnackbarHost oberhalb
 * der Ziele. AppNavEntryProvider verbindet Ziele mit Adaptern;
 * BackStackOperations verändert die Liste der NavKeys.
 *
 * Save und Cancel sind fachliche Aktionen des Editors. Erst NavigateBack
 * führt nach ihrer Verarbeitung zum Pop. Der Back-Fallback von NavDisplay
 * ist davon zu unterscheiden: Er führt selbst keinen Bild-Discard aus.
 *
 * Der SnackbarController besitzt einen Scope oberhalb von NavDisplay.
 * Eine gestartete Meldung kann deshalb nach dem Zielwechsel sichtbar bleiben.
 * Abstände berücksichtigen Systemleisten, Tastatur und den Listen-FAB.
 *
 * Beim Löschen fordert das ViewModel eine Action-Snackbar an. Nur die bestätigte
 * Action sendet ConfirmRemove; Ablauf und Dismiss löschen keinen Datensatz.
 * Es gibt keinen vorgezogenen Listen-Remove und keinen Undo-Zwischenbestand.
 *
 * Saveable-State- und ViewModelStore-Decorator ordnen Zustand einem NavEntry zu.
 * Animationsfunktionen beschreiben die Darstellung, nicht die Persistenzoperation.
 */
