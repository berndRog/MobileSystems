package de.rogallab.mobile.ui.navigation.comp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.shared.ui.navigation.PopReason
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavDisplay
import de.rogallab.mobile.shared.ui.navigation.single.SingleNavigator
import de.rogallab.mobile.shared.ui.navigation.single.rememberSingleNavigationState
import de.rogallab.mobile.ui.navigation.PeopleKey
import de.rogallab.mobile.ui.navigation.PersonKey
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
   val timing = koinInject<AppTiming>()
   val strings = koinInject<IStringProvider>()
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }

   // Das ViewModel der Liste liegt oberhalb der Entries. So bleibt es während
   // eines Editor-Visits erhalten.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Liste und Editor teilen diesen Zustand. Eine Meldung übersteht so den
   // Wechsel zwischen beiden.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   val provider = entryProvider<NavKey> {
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            // Erst die Aktion der Snackbar sendet ConfirmRemove.
            onConfirmRemove = { message, actionLabel, personId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     peopleViewModel.onIntent(
                        PeopleIntent.ConfirmRemove(personId),
                     )
                  },
               )
            },
            onNavigateTo = { personId ->
               navigator.navigateTo(
                  from = key,
                  destination = PersonKey(personId = personId),
               )
            },
         )
      }

      entry<PersonKey> { key ->
         // Das ViewModel liegt im ViewModelStore dieses Entry. Jeder Visit
         // erhält deshalb ein eigenes ViewModel.
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }

         PersonAdapter(
            viewModel = personViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onSaved = { fullName ->
               // Ist dieser Visit nicht mehr aktiv, liefert navigateBack
               // false.
               // Dann erscheint auch keine Meldung.
               if (navigator.navigateBack(from = key, reason = PopReason.SAVE)) {
                  snackbarController.showMessage(
                     strings.getString(R.string.message_person_saved, fullName),
                  )
               }
            },
            onCancelled = {
               navigator.navigateBack(from = key, reason = PopReason.CANCEL)
            },
            onError = { message ->
               if (navigationState.isActive(key)) snackbarController.showError(message)
            },
         )
      }
   }

   SingleNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack,
      animationDuration = timing.animationDuration,
      entryProvider = provider,
   )
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation ordnet die NavKeys den Adaptern zu. Der SingleNavigator
 * prüft die Quelle jeder Navigation. Die Adapter zeigen die Snackbar nur
 * am aktiven Ziel. Der SnackbarController bleibt beim Wechsel erhalten.
 *
 * ConfirmRemove zeigt eine Action-Snackbar. Erst ihre Aktion bestätigt
 * die Löschung. Saved und Cancelled erhalten verschiedene PopReasons.
 *
 * Lernziele:
 * - Sie können fachliche Effects mit Navigation und Snackbar verbinden.
 * - Sie können gemeinsame Navigation für lokale NavKeys verwenden.
 */
