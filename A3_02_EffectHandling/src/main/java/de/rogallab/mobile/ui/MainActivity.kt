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

      // Inhalte dürfen hinter den Systemleisten liegen. Die Scaffolds halten
      // über Insets den nötigen Abstand.
      enableEdgeToEdge()

      setContent {
         // Der Zustand enthält die sichtbare und die wartenden Meldungen.
         val snackbarHostState = remember { SnackbarHostState() }
         val snackbarController = rememberSnackbarController(snackbarHostState)

         AppTheme {
            if (DETAIL) {
               PersonAdapter(
                  viewModel = koinViewModel<PersonViewModel>{
                     // parametersOf(null)
                     parametersOf("01000000-0000-0000-0000-000000000000")
                  },
                  snackbarHostState = snackbarHostState,
                  onMessage = snackbarController::showMessage,
                  onError = snackbarController::showError,
               )
            }
            else {
               PeopleAdapter(
                  viewModel = koinViewModel<PeopleViewModel>(),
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
      // true = Editor (PersonAdapter), false = Liste (PeopleAdapter).
      // Im Editor bestimmt parametersOf die Person, null legt eine neue an.
      private const val DETAIL = true
   }
}

/*
 * Didaktik
 * Die Activity zeigt genau einen Screen: die Liste oder den Editor. So steht
 * der Weg eines Effects im Mittelpunkt. Den Screen wählen Sie im Code aus.
 *
 * Der SnackbarController übernimmt die Anzeige. showSnackbar ist suspendierend
 * und braucht eine Coroutine. Der Controller startet sie. Die Adapter rufen
 * deshalb nur gewöhnliche Funktionen auf.
 *
 * Lernziele
 * - Sie können eine Snackbar mit Zustand und Controller einrichten.
 * - Sie können Callbacks eines Adapters mit der Snackbar verbinden.
 */
