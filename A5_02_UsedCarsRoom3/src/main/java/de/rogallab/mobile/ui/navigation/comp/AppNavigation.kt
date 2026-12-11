package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.navigation.*
import org.koin.compose.koinInject

@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val peopleBackStack = rememberNavBackStack(PeopleKey)
   val carsBackStack = rememberNavBackStack(CarsKey)
   val tDrivesBackStack = rememberNavBackStack(TDrivesKey)
   val selectedTopLevel = rememberSaveable { mutableStateOf(TopLevel.PEOPLE) }
   var currentPopReason by remember { mutableStateOf(PopReason.CANCEL) }
   val navigationAnimations = remember(timing.animationDuration) { NavigationAnimations(timing.animationDuration) }
   val snackbarHostState = remember { SnackbarHostState() }
   // The controller and pending action continuations outlive all destinations.
   val snackbarController = rememberSnackbarController(snackbarHostState)

   fun backStackFor(owner: TopLevel) = when (owner) {
      TopLevel.PEOPLE -> peopleBackStack
      TopLevel.CARS -> carsBackStack
      TopLevel.TDRIVES -> tDrivesBackStack
   }

   fun providerFor(owner: TopLevel) = appNavEntryProvider(
      owner = owner,
      backStack = backStackFor(owner),
      selectedTopLevel = selectedTopLevel,
      onTopLevelSelected = {
         selectedTopLevel.value = it
         val stack = backStackFor(it)
         logNavigationOperation("select $it", stack.lastOrNull(), stack)
      },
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

   // All three calls stay composed at fixed positions, including inactive histories.
   val peopleEntries = rememberDecoratedNavEntries(
      backStack = peopleBackStack,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = providerFor(TopLevel.PEOPLE),
   )
   val carsEntries = rememberDecoratedNavEntries(
      backStack = carsBackStack,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = providerFor(TopLevel.CARS),
   )
   val tDrivesEntries = rememberDecoratedNavEntries(
      backStack = tDrivesBackStack,
      entryDecorators = listOf(
         rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
         rememberViewModelStoreNavEntryDecorator<NavKey>(),
      ),
      entryProvider = providerFor(TopLevel.TDRIVES),
   )

   LaunchedEffect(peopleBackStack, carsBackStack, tDrivesBackStack) {
      logNavigationOperation("initial people", peopleBackStack.lastOrNull(), peopleBackStack)
      logNavigationOperation("initial cars", carsBackStack.lastOrNull(), carsBackStack)
      logNavigationOperation("initial test drives", tDrivesBackStack.lastOrNull(), tDrivesBackStack)
   }

   // Retain exit-through-People, including the previous scene for predictive Back.
   val entries = when (selectedTopLevel.value) {
      TopLevel.PEOPLE -> peopleEntries
      TopLevel.CARS -> peopleEntries + carsEntries
      TopLevel.TDRIVES -> peopleEntries + tDrivesEntries
   }
   NavDisplay(
      modifier = Modifier.fillMaxSize(),
      entries = entries,
      onBack = {
         val owner = selectedTopLevel.value
         val stack = backStackFor(owner)
         currentPopReason = PopReason.CANCEL
         if (stack.size > 1) {
            remove(stack)
         } else if (owner != TopLevel.PEOPLE) {
            selectedTopLevel.value = TopLevel.PEOPLE
            logNavigationOperation("back to PEOPLE from $owner", peopleBackStack.lastOrNull(), peopleBackStack)
         } else {
            remove(stack) // Root protection; Android handles Back when no previous scene exists.
         }
      },
      transitionSpec = navigationAnimations.enterTransitionSpec,
      popTransitionSpec = navigationAnimations.popTransitionSpec(currentPopReason),
      predictivePopTransitionSpec = navigationAnimations.predictivePopTransitionSpec,
   )
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation erzeugt Zustand und verarbeitet Wünsche; nur hier werden Stack-
 * Operationen aufgerufen. Provider lesen lediglich Besitzer-Stack und Auswahl.
 * Der gleiche Fach-Key in einer anderen Historie darf keinen fremden Pop auslösen.
 * Jeder Detailbesuch besitzt eine restaurierbare entryId statt Referenzgleichheit.
 * People bleibt vor Cars/TestDrives dargestellt: Back an deren Wurzel wechselt
 * zu People, ohne Stacks zu leeren; Predictive Back zeigt den passenden Vorgänger.
 * BottomNavigation und SnackbarHost liegen lokal in den Adapter-Scaffolds.
 * Nur Listen zeigen die BottomNavigation. SAVE folgt erfolgreichem Closing,
 * CANCEL akzeptiertem Abbruch; fehlgeschlagene oder gesperrte Aktionen poppen nicht.
 * Der zentrale Controller erhält Queue und Actions. Ein Hostwechsel startet den
 * Material-3-Timeout erneut; es gibt keine manuelle Queue oder Abstandsrechnung.
 */
