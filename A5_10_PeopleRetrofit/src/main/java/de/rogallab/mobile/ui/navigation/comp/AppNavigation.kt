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
import de.rogallab.mobile.ui.people.create_detail.BackReason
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
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }

   // Das Listen-ViewModel liegt oberhalb der Entries. Beim Aktivieren der Liste
   // startet der Adapter einen neuen Read.
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // Der gemeinsame Snackbar-Zustand bleibt beim Wechsel zwischen Liste
   // und Editor erhalten.
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   // Der Provider übersetzt fachliche Keys in UI.
   // Shared verwaltet den Backstack.
   val provider = entryProvider<NavKey> {
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onConfirmRemove = { message, actionLabel, personId ->
               snackbarController.showAction(
                  message = message,
                  actionLabel = actionLabel,
                  onAction = {
                     // Die Aktion verwendet die bestätigte ID
                     // auch nach einem Zielwechsel.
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
         // Jeder Editor-Visit erhält sein ViewModel aus dem
         // ViewModelStore seines Entry.
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }

         PersonAdapter(
            viewModel = personViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onNavigateBack = { reason ->
               // Der Effect meldet abgeschlossenes Speichern
               // oder akzeptiertes Abbrechen.
               navigator.navigateBack(
                  from = key,
                  reason = reason.toPopReason(),
               )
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

private fun BackReason.toPopReason(): PopReason = when (this) {
   BackReason.Save -> PopReason.SAVE
   BackReason.Cancel -> PopReason.CANCEL
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation verbindet Keys, ViewModels, Adapter und Host-Callbacks.
 * SingleNavigationState besitzt Zustand, SingleNavigator Operationen
 * und Guards. Das Listen-ViewModel lebt oberhalb der Ziele;
 * der Editor gehört seinem Entry. Snackbar-State und Controller-Scope
 * überleben Zielwechsel. Nur der aktive Besuch komponiert einen Host;
 * dessen Timeout startet beim Hostwechsel neu. Eine Löschbestätigung behält
 * Listen-ViewModel und Person-ID. Erst ihre Action sendet ConfirmRemove;
 * Ablauf und Dismiss verändern keine Daten. REST, One-Shot Reads
 * und Serverbilder bleiben in ihren bestehenden Datenports und Use Cases.
 * Der Navigator kennt weder Netzwerk noch Bildsession-Regeln. Toolbar-Save,
 * System-Back-Cancel und Closing-Guards bleiben beim Feature.
 */
