package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.theme.AppTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      enableEdgeToEdge()

      setContent {
         val snackbarHostState = remember { SnackbarHostState() }
         val snackbarController = rememberSnackbarController(snackbarHostState)
         // Die Demo wählt hier zwischen Liste und Editor.
         val showPeople = false

         AppTheme {
            if (showPeople) {
               PeopleAdapter(
                  viewModel = koinViewModel<PeopleViewModel>(),
                  snackbarHostState = snackbarHostState,
                  onMessage = snackbarController::showMessage,
                  onError = snackbarController::showError,
               )
            } else {
               val personViewModel = koinViewModel<PersonViewModel> {
                  parametersOf("01000000-0000-0000-0000-000000000000")
               }
               PersonAdapter(
                  viewModel = personViewModel,
                  snackbarHostState = snackbarHostState,
                  onMessage = snackbarController::showMessage,
                  onError = snackbarController::showError,
               )
            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Demo wählt genau einen Screen. showPeople zeigt die Liste.
 *   Der Parameter des PersonViewModels bestimmt Create oder Detail.
 *
 * - Deshalb ist noch kein Coordinator erforderlich. Ein SnackbarController
 *   reicht aus, weil kein Screenwechsel eine Meldung überleben muss.
 *
 * - Effects transportieren bereits aufgelöste Strings. String-Ressourcen
 *   werden im jeweiligen ViewModel über IStringProvider aufgelöst.
 *
 * Lernziele:
 *
 * - Effect-Handling unabhängig von Navigation kennenlernen.
 * - String-Ressourcen im ViewModel über IStringProvider auflösen.
 * - Snackbar-Ausgabe kapseln, ohne selbst CoroutineScope.launch aufzurufen.
 */
