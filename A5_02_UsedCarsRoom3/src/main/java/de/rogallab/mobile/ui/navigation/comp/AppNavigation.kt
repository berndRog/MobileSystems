package de.rogallab.mobile.ui.navigation.comp

import de.rogallab.mobile.AppTiming
import org.koin.compose.koinInject
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.input_detail.comp.CarAdapter
import de.rogallab.mobile.ui.cars.list.CarsIntent
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.cars.list.comp.CarsAdapter
import de.rogallab.mobile.ui.navigation.AppNavigator
import de.rogallab.mobile.ui.navigation.CarKey
import de.rogallab.mobile.ui.navigation.CarsKey
import de.rogallab.mobile.ui.navigation.NavigationAnimations
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PopReason
import de.rogallab.mobile.ui.navigation.TDriveKey
import de.rogallab.mobile.ui.navigation.TDrivesKey
import de.rogallab.mobile.ui.people.create_detail.BackReason
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.tdrives.input_detail.TDriveViewModel
import de.rogallab.mobile.ui.tdrives.input_detail.comp.TDriveAdapter
import de.rogallab.mobile.ui.tdrives.list.TDrivesIntent
import de.rogallab.mobile.ui.tdrives.list.TDrivesViewModel
import de.rogallab.mobile.ui.tdrives.list.comp.TDrivesAdapter
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation(timing: AppTiming = koinInject()) {

   val navigationAnimations = remember(timing.animationDuration) {
      NavigationAnimations(timing.animationDuration)
   }
   val navigationState = rememberAppNavigationState()
   val navigator = remember(navigationState) { AppNavigator(navigationState) }

   // One SnackbarHostState and one controller are shared by all destinations.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   var currentPopReason by remember { mutableStateOf(PopReason.CANCEL) }

   var bottomBarHeight by remember { mutableIntStateOf(0) }
   val currentKey = navigationState.currentBackStack().lastOrNull()
   val showListFab = currentKey == PeopleKey || currentKey == CarsKey || currentKey == TDrivesKey

   // Keep the navigation bar and SnackbarHost in the same Scaffold so the
   // snackbar is placed above the bar on every destination.
   val bottomBar: @Composable () -> Unit = {
      AppBottomNavigationBar(
         navItems = navigationState.navItems,
         currentTopLevelNavItem = navigationState.currentTopLevelNavItem,
         onTopLevelSelected = navigator::switchTopLevel,
      )
   }

   val appEntryProvider = entryProvider {
      entry<PeopleKey> {
         val viewModel = koinViewModel<PeopleViewModel>()
         PeopleAdapter(
            viewModel = viewModel,
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onConfirmRemove = { message, actionLabel, personId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     viewModel.onIntent(PeopleIntent.ConfirmRemove(personId))
                  },
               )
            },
            onNavigateTo = { personId ->
               if (navigationState.currentBackStack().lastOrNull() == PeopleKey) {
                  navigator.add(PersonKey(personId))
               }
            },
         )
      }

      entry<PersonKey> { key ->
         val viewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }
         PersonAdapter(
            viewModel = viewModel,
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onNavigateBack = { reason ->
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  currentPopReason = reason.toPopReason()
                  navigator.remove()
               }
            },
            onNavigateToCar = { carId ->
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  navigator.add(CarKey(carId))
               }
            },
         )
      }

      entry<CarsKey> {
         val viewModel = koinViewModel<CarsViewModel>()
         CarsAdapter(
            viewModel = viewModel,
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onConfirmRemove = { message, actionLabel, carId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     viewModel.onIntent(CarsIntent.ConfirmRemove(carId))
                  },
               )
            },
            onNavigateTo = { carId ->
               if (navigationState.currentBackStack().lastOrNull() == CarsKey) {
                  navigator.add(CarKey(carId))
               }
            },
         )
      }

      entry<CarKey> { key ->
         val viewModel = koinViewModel<CarViewModel> {
            parametersOf(key.carId)
         }
         CarAdapter(
            viewModel = viewModel,
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onNavigateBack = { reason ->
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  currentPopReason = reason.toPopReason()
                  navigator.remove()
               }
            },
         )
      }

      entry<TDrivesKey> {
         val viewModel = koinViewModel<TDrivesViewModel>()
         TDrivesAdapter(
            viewModel = viewModel,
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onConfirmRemove = { message, actionLabel, tDriveId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     viewModel.onIntent(TDrivesIntent.ConfirmRemove(tDriveId))
                  },
               )
            },
            onNavigateTo = { tDriveId ->
               if (navigationState.currentBackStack().lastOrNull() == TDrivesKey) {
                  navigator.add(TDriveKey(tDriveId))
               }
            },
         )
      }

      entry<TDriveKey> { key ->
         val viewModel = koinViewModel<TDriveViewModel> {
            parametersOf(key.tDriveId)
         }
         TDriveAdapter(
            viewModel = viewModel,
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onNavigateBack = { reason ->
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  currentPopReason = reason.toPopReason()
                  navigator.remove()
               }
            },
         )
      }
   }

   Scaffold(
      modifier = Modifier.fillMaxSize(),
      bottomBar = {
         Box(modifier = Modifier.onSizeChanged { bottomBarHeight = it.height }.testTag("bottomNavigationBar")) {
            bottomBar()
         }
      },
      snackbarHost = {
         SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.testTag("snackbarHost")
               .padding(bottom = calculateSnackbarBottomPadding(showListFab, bottomBarHeight)),
         )
      },
   ) { innerPadding ->
      NavDisplay(
         modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
         entries = navigationState.toDecoratedEntries(appEntryProvider),
         onBack = {
            currentPopReason = PopReason.CANCEL
            navigator.remove()
         },
         transitionSpec = navigationAnimations.enterTransitionSpec,
         popTransitionSpec = navigationAnimations.popTransitionSpec(currentPopReason),
         predictivePopTransitionSpec = navigationAnimations.predictivePopTransitionSpec,
      )
   }
}

private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

@Composable
private fun calculateSnackbarBottomPadding(showListFab: Boolean, bottomBarHeight: Int): Dp {
   val density = LocalDensity.current
   val systemBarBottom = ScaffoldDefaults.contentWindowInsets.getBottom(density)
   val imeBottom = WindowInsets.ime.getBottom(density)
   val fabClearance = with(density) { if (showListFab) 88.dp.roundToPx() else 0 }
   // Scaffold already places the host above the bottom bar, including its system inset.
   // Add only the remaining IME height or the 56 dp FAB plus its two 16 dp gaps.
   return with(density) {
      maxOf((imeBottom - maxOf(bottomBarHeight, systemBarBottom)).coerceAtLeast(0), fabClearance).toDp()
   }
}

/*
 * Didaktik und Lernziele
 *
 * - AppNavigation stellt SnackbarHost und Bottom-Navigation im selben Scaffold
 *   bereit. Der gemeinsame State bleibt bei Zielwechseln erhalten.
 * - Die sechs Adapter verwenden Column und Content-Box statt eigener Scaffolds.
 *   TopAppBar und FAB gehören zum Adapter; die Screens bleiben zustandslos.
 * - innerPadding wird einmal angewendet und konsumiert. Die BottomNavigation
 *   bleibt wie bisher auf Listen und Details sichtbar und berücksichtigt die Systemleiste.
 * - Der Snackbar-Abstand berücksichtigt FAB und nur den Teil der Tastaturhöhe,
 *   der nicht schon durch die BottomNavigation abgedeckt ist.
 * - Drei Backstacks benötigen kein zusätzliches Scaffold. Decorators und Effects
 *   erhalten ihren bisherigen Zustand und ihre Lebensdauer.
 * - Aus dem Person-Detail kann über das Fahrzeug-Bottom-Sheet direkt zu
 *   CarKey(carId) navigiert werden. PersonKey bleibt dabei auf dem Backstack.
 * - Listenadapter ergänzen TopAppBar und FAB; Detailadapter ergänzen eine
 *   navigierbare TopAppBar. Die Screens selbst bleiben zustandslos.
 * - Save/Cancel und Predictive Back verwenden weiterhin die bekannten
 *   unterschiedlichen Navigationstransitionen. Verspätete Effects ändern
 *   nur den aktuell sichtbaren Back-Stack-Eintrag.
 */
