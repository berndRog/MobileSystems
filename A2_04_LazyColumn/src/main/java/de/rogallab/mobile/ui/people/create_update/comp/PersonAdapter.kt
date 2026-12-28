package de.rogallab.mobile.ui.people.create_update.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonViewModel

@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
) {
   val tag = "<-PersonAdapter"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Das ViewModel ist hier der Stateholder. Der Adapter sammelt den
   // StateFlow nur, solange die App sichtbar ist.
   val personUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   Scaffold(
      // imePadding: Die Tastatur verkleinert den Scaffold. Felder und
      // Buttons bleiben darüber sichtbar.
      modifier = Modifier.fillMaxSize().imePadding(),
   ) { innerPadding ->
      val contentModifier = Modifier
         .fillMaxSize()
         .padding(innerPadding)
         .consumeWindowInsets(innerPadding)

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
         modifier = contentModifier,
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
 * Der Adapter legt auch den Scaffold an. Sein innerPadding hält den Screen
 * frei von den Systemleisten.
 *
 * Lernziele
 * - Sie können einen Adapter zwischen ViewModel und Screen schreiben.
 * - Sie können den unidirektionalen Datenfluss an MVI erklären.
 */
