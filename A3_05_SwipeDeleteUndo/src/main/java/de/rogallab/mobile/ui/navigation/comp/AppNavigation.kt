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
   // Der Backstack speichert seine Keys. Er übersteht so eine Rotation und
   // das Beenden des Prozesses durch Android.
   val navigationState = rememberSingleNavigationState(startKey = PeopleKey)
   // Der Navigator hält keinen eigenen Zustand. Er ändert nur den Backstack
   // und entsteht deshalb neu, wenn sich der State ändert.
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

   // Erst das Ende der Snackbar ohne Undo gibt die Löschung frei.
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

   // Eine Drehung beendet die Snackbar ohne Ergebnis. Das ViewModel bleibt
   // erhalten und kennt die offenen Undos. Sie erscheinen hier erneut.
   LaunchedEffect(snackbarController) {
      peopleViewModel.stateFlow.value.openUndos.forEach { undo ->
         showUndo(undo.message, undo.actionLabel, undo.personId)
      }
   }

   // Das Log zeigt den Backstack beim Start. Jede weitere Navigation
   // erscheint ebenfalls im Logcat.
   LaunchedEffect(navigator) {
      navigator.logStack("initial")
   }

   // Der entryProvider ordnet jedem Key einen Adapter zu.
   val provider = entryProvider<NavKey> {
      entry<PeopleKey> { key ->
         PeopleAdapter(
            viewModel = peopleViewModel,
            snackbarHostState = snackbarHostState,
            isActiveDestination = navigationState.isActive(key),
            onMessage = snackbarController::showMessage,
            onError = snackbarController::showError,
            onUndo = showUndo,
            // from = key: Der Navigator lehnt Klicks aus einem Entry ab, der
            // nicht mehr aktiv ist. So öffnet ein Doppelklick keinen zweiten
            // Editor.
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
               // false. Dann erscheint auch keine Meldung.
               if (navigator.navigateBack(from = key, reason = PopReason.SAVE)) {
                  snackbarController.showMessage(
                     strings.getString(R.string.message_person_saved, fullName),
                  )
               }
            },
            // Cancel braucht keine Meldung. Der Nutzer hat selbst
            // abgebrochen.
            onCancelled = {
               navigator.navigateBack(from = key, reason = PopReason.CANCEL)
            },
            // Nur der aktive Editor zeigt einen Fehler. Ein Editor in der
            // Exit-Animation bleibt still.
            onError = { message ->
               if (navigationState.isActive(key)) snackbarController.showError(message)
            },
         )
      }
   }

   SingleNavDisplay(
      navState = navigationState,
      // Die Zurück-Geste läuft über den Navigator. Für sie gilt dieselbe
      // Regel wie für navigateBack: Der Start-Screen bleibt erhalten.
      onSystemBack = navigator::onSystemBack,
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
