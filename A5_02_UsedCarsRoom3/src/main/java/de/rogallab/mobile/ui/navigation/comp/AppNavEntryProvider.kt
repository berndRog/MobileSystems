package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.State
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.ui.navigation.TopLevel
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.input_detail.comp.CarAdapter
import de.rogallab.mobile.ui.cars.list.CarsIntent
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.cars.list.comp.CarsAdapter
import de.rogallab.mobile.ui.navigation.CarKey
import de.rogallab.mobile.ui.navigation.CarsKey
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

/** Binds one history owner; feature types never determine the destination stack. */
fun appNavEntryProvider(
   owner: TopLevel,
   backStack: List<NavKey>,
   selectedTopLevel: State<TopLevel>,
   onTopLevelSelected: (TopLevel) -> Unit,
   onNavigateTo: (TopLevel, NavKey, NavKey) -> Unit,
   onNavigateBack: (TopLevel, NavKey, PopReason) -> Unit,
   snackbarHostState: SnackbarHostState,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, () -> Unit) -> Unit,
): (NavKey) -> NavEntry<NavKey> = entryProvider {
   entry<PeopleKey> { key ->
      val viewModel = koinViewModel<PeopleViewModel>()
      PeopleAdapter(
         viewModel = viewModel,
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         selectedTopLevel = selectedTopLevel.value,
         onTopLevelSelected = onTopLevelSelected,
         onMessage = onMessage,
         onError = onError,
         onConfirmRemove = { message, actionLabel, personId ->
            onConfirmRemove(
               message,
               actionLabel,
               {
                  viewModel.onIntent(PeopleIntent.ConfirmRemove(personId))
               },
            )
         },
         onNavigateTo = { personId ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateTo(owner, key, PersonKey(personId))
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
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         onMessage = onMessage,
         onError = onError,
         onNavigateBack = { reason ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateBack(owner, key, reason.toPopReason())
            }
         },
         onNavigateToCar = { carId ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateTo(owner, key, CarKey(carId))
            }
         },
      )
   }

   entry<CarsKey> { key ->
      val viewModel = koinViewModel<CarsViewModel>()
      CarsAdapter(
         viewModel = viewModel,
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         selectedTopLevel = selectedTopLevel.value,
         onTopLevelSelected = onTopLevelSelected,
         onMessage = onMessage,
         onError = onError,
         onConfirmRemove = { message, actionLabel, carId ->
            onConfirmRemove(
               message,
               actionLabel,
               {
                  viewModel.onIntent(CarsIntent.ConfirmRemove(carId))
               },
            )
         },
         onNavigateTo = { carId ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateTo(owner, key, CarKey(carId))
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
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         onMessage = onMessage,
         onError = onError,
         onNavigateBack = { reason ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateBack(owner, key, reason.toPopReason())
            }
         },
      )
   }

   entry<TDrivesKey> { key ->
      val viewModel = koinViewModel<TDrivesViewModel>()
      TDrivesAdapter(
         viewModel = viewModel,
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         selectedTopLevel = selectedTopLevel.value,
         onTopLevelSelected = onTopLevelSelected,
         onMessage = onMessage,
         onError = onError,
         onConfirmRemove = { message, actionLabel, tDriveId ->
            onConfirmRemove(
               message,
               actionLabel,
               {
                  viewModel.onIntent(TDrivesIntent.ConfirmRemove(tDriveId))
               },
            )
         },
         onNavigateTo = { tDriveId ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateTo(owner, key, TDriveKey(tDriveId))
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
         snackbarHostState = snackbarHostState,
         isActiveDestination = selectedTopLevel.value == owner && backStack.lastOrNull() == key,
         onMessage = onMessage,
         onError = onError,
         onNavigateBack = { reason ->
            if (selectedTopLevel.value == owner && backStack.lastOrNull() == key) {
               onNavigateBack(owner, key, reason.toPopReason())
            }
         },
      )
   }
}

private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

/*
 * Didaktik und Lernziele
 *
 * Besitzer und Besuchs-Key identifizieren einen Entry unabhängig vom Fachbereich.
 * People -> Fahrzeug bleibt im People-Stack. Aktivität wird in der Entry-Komposition
 * reaktiv gelesen. Der Provider mutiert keine Stacks, sondern meldet Wünsche.
 * AppNavigation prüft Besitzer und Key erneut. Actions erfassen ursprüngliches
 * ViewModel und Entitäts-ID; ein Bereichswechsel adressiert die Action nicht um.
 */
