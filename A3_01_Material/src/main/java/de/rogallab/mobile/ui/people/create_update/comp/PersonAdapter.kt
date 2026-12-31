package de.rogallab.mobile.ui.people.create_update.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_update.EditorMode
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
) {
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   // sammelt nur, solange die App sichtbar ist
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Pfeil-Zurück speichert: nur in Ready, wie Save
   val actionsEnabled = state.mode == EditorMode.Ready

   Scaffold(
      modifier = Modifier.fillMaxSize().imePadding(), // Tastatur verkleinert den Scaffold
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
         TopAppBar(
            title = {
               // Titel: Anlegen (Create) oder Ändern (Update)
               val title = if (state.isNew) R.string.person_create else R.string.person_update
               Text(stringResource(title))
            },
            // Pfeil-Zurück speichert (wie viele Apps); Cancel verwirft
            navigationIcon = {
               IconButton(
                  enabled = actionsEnabled,
                  onClick = { viewModel.onIntent(PersonIntent.Save) },
               ) {
                  Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_save))
               }
            },
         )
      },
   ) { innerPadding ->
      val contentModifier = Modifier
         .fillMaxSize()
         .padding(innerPadding)
         .consumeWindowInsets(innerPadding) // Insets nicht doppelt rechnen

      // Callbacks statt ViewModel: Screen hängt nur an Parametern
      PersonScreen(
         state = state,
         onIntent = viewModel::onIntent,
         modifier = contentModifier,
      )
   }
}

/*
 * Didaktik
 * Der Adapter steht zwischen ViewModel und Screen. Er sammelt den UiState und
 * gibt ihn an den PersonScreen weiter. Die Intents des Screens reicht er an das
 * ViewModel weiter. Der Screen kennt das ViewModel deshalb nicht.
 *
 * Das Scaffold ordnet TopAppBar und Inhalt an. Es berechnet den Abstand zu den
 * Systemleisten und zur TopAppBar. Der Adapter gibt ihn als innerPadding
 * weiter.
 *
 * Der Titel kommt aus den Ressourcen. Android wählt den Text passend zur
 * Sprache des Geräts.
 *
 * Lernziele
 * - Sie können die Aufgaben von ViewModel, Adapter und Screen unterscheiden.
 * - Sie können einen Screen mit Scaffold und TopAppBar aufbauen.
 */
