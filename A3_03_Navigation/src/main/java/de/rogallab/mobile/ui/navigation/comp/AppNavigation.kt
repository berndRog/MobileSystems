package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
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
 * Hält den gespeicherten Backstack, gemeinsamen Snackbar-State und übergreifenden Controller.
 * Feature adapters request host actions through callbacks; NavEntry decorators
 * Entry-State erhalten und für jeden Entry einen eigenen ViewModelStore bereitstellen.
 */
@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()

   val navigationAnimations = remember(timing.animationDuration) {
      NavigationAnimations(timing.animationDuration)
   }
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(TAG, "Composition #${nComp.intValue++}") }

   // Erzeugt den speicherbaren Standard-Backstack von Navigation 3.
   val backStack = rememberNavBackStack(PeopleKey)

   // Ein SnackbarHostState überlebt Hostwechsel zwischen Destinations-Scaffolds.
   val snackbarHostState = remember { SnackbarHostState() }
   // Controller und CoroutineScope leben oberhalb von NavDisplay. Deshalb kann eine
   // von einer Destination gestartete Snackbar nach der Navigation aktiv bleiben.
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   // Sichtbare Entfernen-Animation für Save oder Cancel auswählen.
   var currentPopReason by remember { mutableStateOf(PopReason.CANCEL) }

   val navEntryProvider = appNavEntryProvider(
      backStack = backStack,
      snackbarHostState = snackbarHostState,
      onMessage = snackbarController::showMessage,
      onError = snackbarController::showError,
      onNavigateBack = { from, reason ->
         if (backStack.lastOrNull() == from && backStack.size > 1) {
            currentPopReason = reason
            remove(backStack)
         }
      },
      onNavigateTo = { from, destination ->
         if (backStack.lastOrNull() == from) add(destination, backStack)
      },
   )

   // Protokolliert den initialen oder wiederhergestellten Backstack.
   LaunchedEffect(backStack) {
      logNavigationOperation("initial", backStack.lastOrNull(), backStack)
   }

   val entries = rememberDecoratedNavEntries(
      backStack = backStack,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = navEntryProvider,
   )

   NavDisplay(
      modifier = Modifier.fillMaxSize(),
      entries = entries,

      // Fallback für unbehandeltes Back: Oberste Destination mit Cancel-Animation entfernen.
      // A3_03 besitzt keine abschließbare Ressourcen-Session: System Back kehrt ohne Speichern zurück.
      onBack = {
         if (backStack.size > 1) {
            currentPopReason = PopReason.CANCEL
            remove(backStack)
         }
      },

      // Richtung und abgeschlossener Save-/Cancel-Grund bestimmen die sichtbare Transition.
      transitionSpec = navigationAnimations.enterTransitionSpec,
      popTransitionSpec =
         navigationAnimations.popTransitionSpec(currentPopReason),
      predictivePopTransitionSpec =
         navigationAnimations.predictivePopTransitionSpec,

   )
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt Backstack, SnackbarHostState und SnackbarController.
 * Dessen CoroutineScope lebt oberhalb von NavDisplay und überlebt Zielwechsel.
 * Der EntryProvider reicht Zustand und Callbacks an die Screen-Adapter weiter.
 * Layout, FAB, Insets und IME gehören zu deren Scaffolds, nicht zur Navigation.
 *
 * Der Provider liest das Backstack-Ende reaktiv im jeweiligen Entry-Inhalt und
 * vergleicht den vollständigen Key inklusive Besuchs-ID. Verschiedene Editoren werden
 * unterschieden; wiederhergestellte wertgleiche Keys behalten ihre Entry-Zuordnung.
 * Während Predictive Back bleibt der aktuelle Eintrag bis zum tatsächlichen Pop
 * zuständig; ein Gestenabbruch ändert den aktiven SnackbarHost nicht.
 *
 * Material-3-SnackbarHost startet beim Eintritt seinen Timeout für die aktuelle
 * Meldung neu. Ein Hostwechsel kann ihre Anzeigedauer daher verlängern.
 * Das ist hier akzeptiert: Meldung, Queue und Action bleiben im gemeinsamen State.
 * Es gibt weder konkurrierende Hosts noch eine eigene Timeout- oder Queue-Verwaltung.
 *
 * Save/Cancel, Decorators und Transitionen behalten ihre bisherige Aufgabe.
 * System-Back schließt ohne Speichern direkt über den Navigations-Fallback.
 * Cancel sendet weiterhin den fachlichen Cancel-Intent; Busy-Save blockiert Back.
 * Es gibt keine Bildsession, Löschbestätigung oder Undo-Verwaltung.
 * Scaffolds sind Layout-Container, keine Architekturgrenzen.
 */
