package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.input_detail.comp.CarAdapter
import de.rogallab.mobile.ui.cars.list.CarsIntent
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.cars.list.comp.CarsAdapter
import de.rogallab.mobile.ui.navigation.CarKey
import de.rogallab.mobile.ui.navigation.CarsKey
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.ui.navigation.TDriveKey
import de.rogallab.mobile.ui.navigation.TDrivesKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.common.BackReason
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
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   // Der Host hält Navigationszustand und Navigator oberhalb
   // der einzelnen Entries.
   val timing = koinInject<AppTiming>()
   val strings = koinInject<IStringProvider>()
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Die Listen-ViewModels bleiben bei Editor-Visits und Tabwechseln erhalten.
   val peopleViewModel = koinViewModel<PeopleViewModel>()
   val carsViewModel = koinViewModel<CarsViewModel>()
   val tDrivesViewModel = koinViewModel<TDrivesViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Liste
   // und Editor erhalten.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)
   LaunchedEffect(Unit) { navigator.logStacks("initial") }

   // Der EntryProvider bindet jeden Entry an den Owner seines Backstacks.
   MultiNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
   ) { owner ->
      entryProvider {
         entry<PeopleKey> { key ->
            PeopleAdapter(
               viewModel = peopleViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onConfirmRemove = { message, actionLabel, personId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { peopleViewModel.onIntent(PeopleIntent.ConfirmRemove(personId)) },
                  )
               },
               onNavigateTo = { personId ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = PersonKey(personId = personId),
                  )
               },
            )
         }

         entry<PersonKey> { key ->
            // Der Decorator stellt den ViewModelStore dieses Visits bereit.
            val viewModel = koinViewModel<PersonViewModel> { parametersOf(key.personId) }
            PersonAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onSaved = { fullName ->
                  // Ist dieser Visit nicht mehr aktiv, liefert navigateBack
                  // false. Dann erscheint auch keine Meldung.
                  if (navigator.navigateBack(owner = owner, from = key, reason = PopReason.SAVE)) {
                     snackbarController.showMessage(
                        strings.getString(R.string.message_person_saved, fullName),
                     )
                  }
               },
               onCancelled = {
                  navigator.navigateBack(owner = owner, from = key, reason = PopReason.CANCEL)
               },
               onError = { message ->
                  if (navigationState.isActive(owner = owner, key = key)) {
                     snackbarController.showError(message)
                  }
               },
               onNavigateToCar = { carId ->
                  // Das vom Personenformular geöffnete Fahrzeug bleibt
                  // im Backstack desselben Owners.
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = CarKey(carId = carId),
                  )
               },
            )
         }

         entry<CarsKey> { key ->
            CarsAdapter(
               viewModel = carsViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onConfirmRemove = { message, actionLabel, carId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { carsViewModel.onIntent(CarsIntent.ConfirmRemove(carId)) },
                  )
               },
               onNavigateTo = { carId ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = CarKey(carId = carId),
                  )
               },
            )
         }

         entry<CarKey> { key ->
            // Der Decorator stellt den ViewModelStore dieses Visits bereit.
            val viewModel = koinViewModel<CarViewModel> { parametersOf(key.carId) }
            CarAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onSaved = { displayName ->
                  // Ist dieser Visit nicht mehr aktiv, liefert navigateBack
                  // false. Dann erscheint auch keine Meldung.
                  if (navigator.navigateBack(owner = owner, from = key, reason = PopReason.SAVE)) {
                     snackbarController.showMessage(
                        strings.getString(R.string.message_car_saved, displayName),
                     )
                  }
               },
               onCancelled = {
                  navigator.navigateBack(owner = owner, from = key, reason = PopReason.CANCEL)
               },
               onError = { message ->
                  if (navigationState.isActive(owner = owner, key = key)) {
                     snackbarController.showError(message)
                  }
               },
            )
         }

         entry<TDrivesKey> { key ->
            TDrivesAdapter(
               viewModel = tDrivesViewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               selectedTopLevel = navigationState.selectedTopLevel,
               onTopLevelSelected = navigator::selectTab,
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onConfirmRemove = { message, actionLabel, tDriveId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { tDrivesViewModel.onIntent(TDrivesIntent.ConfirmRemove(tDriveId)) },
                  )
               },
               onNavigateTo = { tDriveId ->
                  navigator.navigateTo(
                     owner = owner,
                     from = key,
                     destination = TDriveKey(tDriveId = tDriveId),
                  )
               },
            )
         }

         entry<TDriveKey> { key ->
            // Der Decorator stellt den ViewModelStore dieses Visits bereit.
            val viewModel = koinViewModel<TDriveViewModel> { parametersOf(key.tDriveId) }
            TDriveAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onMessage = snackbarController::showMessage,
               onError = snackbarController::showError,
               onNavigateBack = { reason ->
                  // Das Feature hat Save oder Cancel und seine
                  // Busy- und Closing-Guards verarbeitet.
                  navigator.navigateBack(
                     owner = owner,
                     from = key,
                     reason = reason.toPopReason(),
                  )
               },
            )
         }

      }
   }
}

// Der Host ordnet dem fachlichen Abschluss die passende Rückwärtsanimation zu.
private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verdrahtet die sechs fachlichen Ziele, ihre ViewModels
 * und Callbacks. NavigationState hält drei Historien und die Auswahl;
 * MultiNavigator prüft Besitzer und auslösenden Besuch vor jeder Operation.
 * NavigationEntries dekoriert alle Historien dauerhaft, MultiNavDisplay
 * übernimmt Darstellung, Transitionen und Back. Die Listen-ViewModels leben
 * oberhalb der Ziele; Detail-ViewModels gehören ihrem konkreten Entry.
 * Die fachlichen Koin-Parameter bleiben die jeweiligen IDs. Person -> Fahrzeug
 * bleibt im People-Stack. Fahrzeug-Back kehrt zur unveränderten Person zurück.
 * Personen-/Fahrzeugauswahl in Formularen bleibt fachliche UI.
 * Save und Cancel werden zuerst im Feature verarbeitet; Busy-Guards,
 * Bildsession und NavigationBackHandler bleiben in den Adaptern.
 * Erst ein akzeptiertes Closing meldet SAVE beziehungsweise CANCEL.
 * Der MultiNavigator führt keine Fachlogik aus. Snackbar-State
 * und Controller-Scope überleben Ziel- und Bereichswechsel. Actions behalten
 * Listen-ViewModel und Entitäts-ID. Nur der aktive Entry zeigt einen Host;
 * beim Hostwechsel startet dessen akzeptierter Material-Timeout neu.
 * Scaffolds, FAB, BottomNavigation, IME und Insets bleiben bei den Adaptern.
 */
