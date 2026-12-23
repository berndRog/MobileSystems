package de.rogallab.mobile.ui.people.create_detail.comp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_detail.PersonScreen
import de.rogallab.mobile.ui.people.create_detail.mvi.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.mvi.PersonViewModel

@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   modifier: Modifier
) {
   val tag = "<-PersonAdapter"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Das ViewModel ist hier der Stateholder. Der Adapter sammelt den
   // StateFlow nur, solange die App sichtbar ist.
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   Scaffold(
      modifier = Modifier.fillMaxSize()
   ) { innerPadding ->

      val modifier =

      PersonScreen(
         firstName = personUiState.form.firstName,           // State ↓
         onFirstNameChange = { firstName: String ->            // Event ↑
            viewModel.onIntent(PersonIntent.FirstNameChange(firstName))
         },
         lastName = personUiState.form.lastName,             // State ↓
         onLastNameChange = { lastName: String ->              // Event ↑
            viewModel.onIntent(PersonIntent.LastNameChange(lastName))
         },
         onSave = { viewModel.onIntent(PersonIntent.Save) },
         onCancel = { viewModel.onIntent(PersonIntent.Cancel) },
         modifier = Modifier
            .padding(innerPadding)
            .padding(horizontal = 16.dp)
            .fillMaxSize()
      )
   }

}

/*
 * Didaktik
 * Der Adapter verbindet zwei Schnittstellen. Zum ViewModel spricht er mit
 * PersonUiState und PersonIntent. Zum PersonScreen spricht er mit einfachen
 * Werten und Callbacks. Fachliche Logik enthält er nicht.
 *
 * Der Datenfluss läuft in eine Richtung. Der State kommt vom ViewModel zum
 * Screen. Benutzeraktionen gehen als Intents zurück zum ViewModel.
 *
 * Lernziele
 * - Sie können einen Adapter zwischen ViewModel und Screen schreiben.
 * - Sie können den unidirektionalen Datenfluss an MVI erklären.
 */
