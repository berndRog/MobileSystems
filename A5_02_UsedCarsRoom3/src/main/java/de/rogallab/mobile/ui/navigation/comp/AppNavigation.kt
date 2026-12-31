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
import de.rogallab.mobile.ui.cars.create_update.CarViewModel
import de.rogallab.mobile.ui.cars.create_update.comp.CarAdapter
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
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.create_update.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.tdrives.create_update.TDriveViewModel
import de.rogallab.mobile.ui.tdrives.create_update.comp.TDriveAdapter
import de.rogallab.mobile.ui.tdrives.list.TDrivesIntent
import de.rogallab.mobile.ui.tdrives.list.TDrivesViewModel
import de.rogallab.mobile.ui.tdrives.list.comp.TDrivesAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val strings = koinInject<IStringProvider>()
   // je Tab ein eigener Backstack
   val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
   // ohne eigenen State: ändert nur die Backstacks
   val navigator = remember(navigationState) { MultiNavigator(navigationState) }

   // Listen-ViewModels über den Entries: leben bei Editor-Visit und Tab-Wechsel
   val peopleViewModel = koinViewModel<PeopleViewModel>()
   val carsViewModel = koinViewModel<CarsViewModel>()
   val tDrivesViewModel = koinViewModel<TDrivesViewModel>()

   // geteilt: Meldung übersteht den Wechsel
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(snackbarHostState)
   LaunchedEffect(Unit) { navigator.logStacks("initial") } // Backstacks beim Start ins Log

   // owner: Tab, zu dem ein Entry gehört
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
               // erst die Snackbar-Aktion sendet ConfirmRemove
               onConfirmRemove = { message, actionLabel, personId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { peopleViewModel.onIntent(PeopleIntent.ConfirmRemove(personId)) },
                  )
               },
               // from = key: Klick aus inaktivem Entry abgelehnt (kein zweiter Editor)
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
            // ViewModelStore des Entry: jeder Visit eigenes ViewModel
            val viewModel = koinViewModel<PersonViewModel> { parametersOf(key.personId) }
            PersonAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onSaved = { fullName ->
                  // false, wenn Visit nicht mehr aktiv: dann keine Meldung
                  if (navigator.navigateBack(owner = owner, from = key, reason = PopReason.SAVE)) {
                     snackbarController.showMessage(
                        strings.getString(R.string.message_person_saved, fullName),
                     )
                  }
               },
               onCancelled = { // ohne Meldung: Nutzer hat selbst abgebrochen
                  navigator.navigateBack(owner = owner, from = key, reason = PopReason.CANCEL)
               },
               // nur der aktive Editor zeigt Fehler
               onError = { message ->
                  if (navigationState.isActive(owner = owner, key = key)) {
                     snackbarController.showError(message)
                  }
               },
               // Auto bleibt im Tab der Person: Back führt zum Editor zurück
               onNavigateToCar = { carId ->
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
               // erst die Snackbar-Aktion sendet ConfirmRemove
               onConfirmRemove = { message, actionLabel, carId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { carsViewModel.onIntent(CarsIntent.ConfirmRemove(carId)) },
                  )
               },
               // from = key: Klick aus inaktivem Entry abgelehnt (kein zweiter Editor)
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
            // ViewModelStore des Entry: jeder Visit eigenes ViewModel
            val viewModel = koinViewModel<CarViewModel> { parametersOf(key.carId) }
            CarAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onSaved = { displayName ->
                  // false, wenn Visit nicht mehr aktiv: dann keine Meldung
                  if (navigator.navigateBack(owner = owner, from = key, reason = PopReason.SAVE)) {
                     snackbarController.showMessage(
                        strings.getString(R.string.message_car_saved, displayName),
                     )
                  }
               },
               onCancelled = { // ohne Meldung: Nutzer hat selbst abgebrochen
                  navigator.navigateBack(owner = owner, from = key, reason = PopReason.CANCEL)
               },
               // nur der aktive Editor zeigt Fehler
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
               // erst die Snackbar-Aktion sendet ConfirmRemove
               onConfirmRemove = { message, actionLabel, tDriveId ->
                  snackbarController.showAction(
                     message = message,
                     actionLabel = actionLabel,
                     onAction = { tDrivesViewModel.onIntent(TDrivesIntent.ConfirmRemove(tDriveId)) },
                  )
               },
               // from = key: Klick aus inaktivem Entry abgelehnt (kein zweiter Editor)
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
            // ViewModelStore des Entry: jeder Visit eigenes ViewModel
            val viewModel = koinViewModel<TDriveViewModel> { parametersOf(key.tDriveId) }
            TDriveAdapter(
               viewModel = viewModel,
               snackbarHostState = snackbarHostState,
               isActiveDestination = navigationState.isActive(owner = owner, key = key),
               onSaved = {
                  // false, wenn Visit nicht mehr aktiv: dann keine Meldung
                  if (navigator.navigateBack(owner = owner, from = key, reason = PopReason.SAVE)) {
                     snackbarController.showMessage(
                        strings.getString(R.string.message_tdrive_saved),
                     )
                  }
               },
               onCancelled = { // ohne Meldung: Nutzer hat selbst abgebrochen
                  navigator.navigateBack(owner = owner, from = key, reason = PopReason.CANCEL)
               },
               // nur der aktive Editor zeigt Fehler
               onError = { message ->
                  if (navigationState.isActive(owner = owner, key = key)) {
                     snackbarController.showError(message)
                  }
               },
            )
         }
      }
   }
}

/*
 * Didaktik
 * AppNavigation verbindet die Features mit der Navigation. Hier treffen
 * NavKeys, ViewModels, Adapter und Snackbar zusammen. Kein Feature kennt ein
 * anderes Feature.
 *
 * Drei Tabs bedeuten drei Backstacks. Beim Wechsel des Tabs bleibt jeder
 * Backstack bestehen, auch die Scrollposition seiner Liste. System Back führt
 * zuerst im gewählten Tab zurück, dann zum ersten Tab. Erst von dort verlässt
 * er die App.
 *
 * Der Editor einer Person kann eines ihrer Autos öffnen. Beide Entries liegen
 * dann übereinander. Nur der oberste ist sichtbar. Das ViewModel der Person
 * lebt darunter weiter und behält die ungespeicherten Eingaben.
 *
 * Jeder Callback nennt mit owner und key seinen Absender. Der Navigator führt
 * ihn nur aus, wenn dieser Visit noch aktiv ist. Ein später Effect bleibt so
 * ohne Folgen.
 *
 * Lernziele
 * - Sie können mehrere Tabs mit eigenen Backstacks einbinden.
 * - Sie können aus einem Editor einen zweiten Editor öffnen.
 * - Sie können die Lebensdauer eines ViewModels aus seiner Position ableiten.
 */
