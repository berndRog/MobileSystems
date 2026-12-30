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
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist. Im
   // Hintergrund zeichnet niemand den Screen.
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Der Pfeil speichert. Er gilt deshalb nur in Ready, wie der Button Save.
   val actionsEnabled = state.mode == EditorMode.Ready

   Scaffold(
      // imePadding: Die Tastatur verkleinert den Scaffold. Felder und
      // Buttons bleiben darüber sichtbar.
      modifier = Modifier.fillMaxSize().imePadding(),
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
         TopAppBar(
            title = {
               // Der Titel zeigt, ob der Editor anlegt oder ändert.
               val title = if (state.isNew) R.string.person_create else R.string.person_update
               Text(stringResource(title))
            },
            // Wie in vielen Android-Apps speichert der Pfeil zurück die
            // Eingaben. Ohne Speichern verwirft Cancel die Eingaben.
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
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein zweites
      // Mal einrechnet.
      val contentModifier = Modifier
         .fillMaxSize()
         .padding(innerPadding)
         .consumeWindowInsets(innerPadding)

      // Der Screen erhält Callbacks statt des ViewModels. So hängt er nur von
      // seinen Parametern ab.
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
