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
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.create_update.comp.PersonAdapter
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
   // Backstack speichert Keys: übersteht Rotation und Prozessende
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   // Navigator ohne eigenen State: ändert nur den Backstack
   val navigator = remember(navigationState) {
      SingleNavigator(navigationState)
   }

   // über den Entries: lebt während des Editors
   val peopleViewModel = koinViewModel<PeopleViewModel>()

   // geteilt: Meldung übersteht den Wechsel
   val snackbarHostState = remember { SnackbarHostState() }
   val snackbarController = rememberSnackbarController(
      snackbarHostState = snackbarHostState,
   )

   // erst das Ende ohne Undo gibt die Löschung frei
   val showUndo = { message: String, actionLabel: String, personId: String ->
      snackbarController.showAction(
         message = message,
         actionLabel = actionLabel,
         onAction = {
            peopleViewModel.onIntent(PeopleIntent.UndoRemove(personId))
         },
         onDismiss = {
            peopleViewModel.onIntent(PeopleIntent.CommitRemove(personId))
         },
      )
   }

   // Drehung beendet die Snackbar: offene Undos aus dem ViewModel erneut zeigen
   LaunchedEffect(snackbarController) {
      peopleViewModel.stateFlow.value.openUndos.forEach { undo ->
         showUndo(undo.message, undo.actionLabel, undo.personId)
      }
   }

   // Backstack beim Start ins Log
   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   val provider = entryProvider<NavKey> { // Key → Adapter
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onUndo = showUndo,
            // from = key: Klick aus inaktivem Entry abgelehnt (kein zweiter Editor)
            onNavigateTo = { personId ->
               navigator.navigateTo(
                  from = key,
                  destination = PersonKey(personId = personId),
               )
            },
         )
      }

      entry<PersonKey> { key ->
         // ViewModelStore des Entry: jeder Visit eigenes ViewModel
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(key.personId)
         }

         PersonAdapter(
            viewModel = personViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onSaved = { fullName ->
               // false, wenn Visit nicht mehr aktiv: dann keine Meldung
               if (navigator.navigateBack(from = key, reason = PopReason.SAVE)) {
                  snackbarController.showMessage(
                     strings.getString(R.string.message_person_saved, fullName),
                  )
               }
            },
            onCancelled = { // ohne Meldung: Nutzer hat selbst abgebrochen
               navigator.navigateBack(from = key, reason = PopReason.CANCEL)
            },
            // nur der aktive Editor zeigt Fehler
            onError = { message ->
               if (navigationState.isActive(key)) snackbarController.showError(message)
            },
         )
      }
   }

   SingleNavDisplay(
      navState = navigationState,
      onSystemBack = navigator::onSystemBack, // Regel wie navigateBack: Start-Screen bleibt
      animationDuration = timing.animationDuration,
      entryProvider = provider,
   )
}

/*
 * Didaktik
 * AppNavigation verbindet die Features mit der Navigation. Hier treffen
 * NavKeys, ViewModels, Adapter und Snackbar zusammen. Kein Feature kennt ein
 * anderes Feature.
 *
 * Der Editor meldet Saved oder Cancelled. Das sind fachliche Ergebnisse.
 * Shared kennt nur den PopReason, und dieser wählt die Animation.
 * AppNavigation übersetzt zwischen beiden Welten. Deshalb bleibt Shared
 * unabhängig von der App.
 *
 * Jeder Callback nennt mit key seinen Absender. Der Navigator führt ihn nur
 * aus, wenn dieser Visit noch aktiv ist. Ein doppelter Klick oder ein später
 * Effect bleibt so ohne Folgen.
 *
 * Die Lebensdauer folgt der Position im Code. Das ViewModel der Liste liegt
 * oberhalb der Entries und bleibt erhalten. Das ViewModel des Editors gehört
 * zu seinem Entry und endet mit ihm.
 *
 * Das ist für Undo wichtig. Die Snackbar bleibt auch sichtbar, wenn der Nutzer
 * zum Editor wechselt. Ihr Ergebnis erreicht trotzdem das ViewModel der Liste.
 * Eine Drehung beendet die Snackbar dagegen. Deshalb zeigt AppNavigation die
 * offenen Undos des ViewModels danach erneut.
 *
 * Lernziele
 * - Sie können fachliche Effects mit der technischen Navigation verbinden.
 * - Sie können einen Callback an seinen Visit binden.
 * - Sie können die Lebensdauer eines ViewModels aus seiner Position ableiten.
 */
