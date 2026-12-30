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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.people.create_update.EditorMode
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonIntent
import de.rogallab.mobile.ui.people.create_update.PersonViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonAdapter(
   viewModel: PersonViewModel,
   // Die Activity besitzt SnackbarHostState und Controller. Der Adapter muss
   // nur wissen, wohin er einen Text meldet.
   snackbarHostState: SnackbarHostState,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-PersonAdapter", "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist. Im
   // Hintergrund zeichnet niemand den Screen.
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()

   // EffectHandler sammelt die Effects. Jeder Effect kommt genau einmal an.
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is PersonEffect.ShowMessage -> onMessage(effect.message)
         is PersonEffect.ShowError -> onError(effect.message)
      }
   }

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
      // Das Scaffold setzt die Snackbar an den unteren Rand und hält dabei
      // Abstand zu den Systemleisten.
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
 * Der Adapter steht zwischen ViewModel und Screen. Aus dem ViewModel kommen
 * zwei Ströme. Den UiState gibt er an den PersonScreen weiter. Die Effects
 * übersetzt er in Callbacks.
 *
 * Beide Ströme verhalten sich verschieden. Ein StateFlow liefert immer den
 * letzten Wert, auch nach einer Drehung. Ein Effect ist nach dem Empfang
 * verbraucht.
 *
 * Das Scaffold ordnet TopAppBar und Snackbar an. Der Adapter zeigt die Snackbar
 * nicht selbst. Er meldet nur den Text über onMessage oder onError.
 *
 * Lernziele
 * - Sie können UiState und Effects getrennt sammeln.
 * - Sie können die Aufgaben von ViewModel, Adapter und Screen unterscheiden.
 */
