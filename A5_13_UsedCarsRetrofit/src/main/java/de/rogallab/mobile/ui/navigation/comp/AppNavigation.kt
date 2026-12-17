package de.rogallab.mobile.ui.navigation.comp

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.IStringProvider
import org.koin.compose.koinInject
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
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
import de.rogallab.mobile.ui.navigation.CarListKey
import de.rogallab.mobile.ui.navigation.ITopLevelNavItem
import de.rogallab.mobile.ui.navigation.NavigationAnimations
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.navigation.PersonListKey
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

   val strings = koinInject<IStringProvider>()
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

   // The SnackbarHost and navigation bar share a Scaffold, so the snackbar
   // remains above the bar and the nested list FAB.
   val bottomBar: @Composable () -> Unit = {
      AppBottomNavigationBar(
         navItems = navigationState.navItems,
         currentTopLevelNavItem = navigationState.currentTopLevelNavItem,
         onTopLevelSelected = navigator::switchTopLevel,
      )
   }

   val appEntryProvider = entryProvider {
      entry<PersonListKey> { key ->
         val viewModel = koinViewModel<PeopleViewModel>()
         PeopleAdapter(
            viewModel = viewModel,
            isActiveDestination = navigationState.currentBackStack().lastOrNull() == key,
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
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  navigator.push(PersonKey(personId))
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
            isActiveDestination = navigationState.currentBackStack().lastOrNull() == key,
            onError = { message ->
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  snackbarController.showError(message)
               }
            },
            onSaved = { fullName ->
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  currentPopReason = PopReason.SAVE
                  navigator.pop()
                  snackbarController.showMessage(strings.getString(R.string.message_person_saved, fullName))
               }
            },
            onCancelled = {
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  currentPopReason = PopReason.CANCEL
                  navigator.pop()
               }
            },
            onNavigateToCar = { carId ->
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  navigator.push(CarKey(carId))
               }
            },
         )
      }

      entry<CarListKey> { key ->
         val viewModel = koinViewModel<CarsViewModel>()
         CarsAdapter(
            viewModel = viewModel,
            isActiveDestination = navigationState.currentBackStack().lastOrNull() == key,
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
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  navigator.push(CarKey(carId))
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
                  navigator.pop()
               }
            },
         )
      }

      entry<TDrivesKey> { key ->
         val viewModel = koinViewModel<TDrivesViewModel>()
         TDrivesAdapter(
            viewModel = viewModel,
            isActiveDestination = navigationState.currentBackStack().lastOrNull() == key,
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
               if (navigationState.currentBackStack().lastOrNull() == key) {
                  navigator.push(TDriveKey(tDriveId))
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
                  navigator.pop()
               }
            },
         )
      }
   }

   Scaffold(
      bottomBar = bottomBar,
      snackbarHost = {
         SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.imePadding().padding(bottom = 112.dp),
         )
      },
   ) { innerPadding ->
      NavDisplay(
         modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
         entries = navigationState.toDecoratedEntries(appEntryProvider),
         onBack = {
            currentPopReason = PopReason.CANCEL
            navigator.pop()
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
private fun AppBottomNavigationBar(
   navItems: List<ITopLevelNavItem>,
   currentTopLevelNavItem: ITopLevelNavItem,
   onTopLevelSelected: (ITopLevelNavItem) -> Unit,
) {
   NavigationBar {
      navItems.forEach { item ->
         val selected = item == currentTopLevelNavItem
         val label = stringResource(item.labelResourceId)
         NavigationBarItem(
            modifier = Modifier.testTag("nav-${item.logLabel}"),
            selected = selected,
            onClick = { onTopLevelSelected(item) },
            icon = {
               Icon(
                  imageVector = if (selected) item.iconActive else item.iconOutlined,
                  contentDescription = label,
               )
            },
            label = { Text(label) },
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - AppNavigation stellt SnackbarHost und Bottom-Navigation im selben Scaffold
 *   bereit. Der gemeinsame State bleibt bei Zielwechseln erhalten.
 * - Jeder Adapter stellt seinen Scaffold mit TopAppBar bereit.
 * - Aus dem Person-Detail kann über das Fahrzeug-Bottom-Sheet direkt zu
 *   CarKey(carId) navigiert werden. PersonKey bleibt dabei auf dem Backstack.
 * - Listenadapter ergänzen TopAppBar und FAB; Detailadapter ergänzen eine
 *   navigierbare TopAppBar. Die Screens selbst bleiben zustandslos.
 * - Save/Cancel und Predictive Back verwenden weiterhin die bekannten
 *   unterschiedlichen Navigationstransitionen.
 */
