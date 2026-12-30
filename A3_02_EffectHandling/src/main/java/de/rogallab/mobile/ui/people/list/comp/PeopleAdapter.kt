package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.ui.people.list.PeopleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleAdapter(
   viewModel: PeopleViewModel,
   // Die Activity besitzt SnackbarHostState und Controller. Der Adapter muss
   // nur wissen, wohin er einen Text meldet.
   snackbarHostState: SnackbarHostState,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist. Das
   // ViewModel beobachtet Room unabhängig davon.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()

   // EffectHandler sammelt die Effects. Jeder Effect kommt genau einmal an.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
      }
   }

   // Die Liste ist der einzige Screen. Exit beendet deshalb die Activity.
   val activity = LocalActivity.current

   Scaffold(
      topBar = {
         TopAppBar(
            navigationIcon = {
               IconButton(onClick = {
                  Alog.d(tag, "Exit Application")
                  activity?.finish()
               }) {
                  Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                     contentDescription = "Exit")
               }
            },
            title = { Text(text = stringResource(R.string.people_list)) }
         )
      },
      // Das Scaffold setzt die Snackbar an den unteren Rand und hält dabei
      // Abstand zu den Systemleisten.
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      floatingActionButton = {
         ExtendedFloatingActionButton(
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create) },
            // Der Text beschreibt die Aktion schon. Das Icon braucht deshalb
            // keine eigene Beschreibung für den Screenreader.
            icon = {
               Icon(imageVector = Icons.Default.Add,
                  contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create)) },
         )
      },
   ) { innerPadding ->
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein zweites
      // Mal einrechnet.
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding)
         .consumeWindowInsets(innerPadding)
      // Der Screen erhält Callbacks statt des ViewModels. So hängt er nur von
      // seinen Parametern ab.
      PeopleScreen(
         state = peopleUiState,
         onRetry = { viewModel.onIntent(PeopleIntent.RetryLoad) },
         onUpdate = { viewModel.onIntent(PeopleIntent.Update(it)) },
         onRemove = { viewModel.onIntent(PeopleIntent.Remove(it)) },
         modifier = contentModifier,
      )
   }
}

/*
 * Didaktik
 * Der Adapter verbindet PeopleViewModel und PeopleScreen. Er sammelt den
 * UiState und gibt ihn an den Screen weiter. Aus den Callbacks des Screens
 * macht er Intents. Ein Klick auf den Löschbutton wird so zu Remove.
 *
 * Der UiState wird nur gesammelt, solange die App sichtbar ist. Das spart
 * Arbeit im Hintergrund. Das ViewModel beobachtet Room trotzdem weiter. Beim
 * Zurückkehren ist die Liste deshalb sofort aktuell.
 *
 * Das Scaffold ordnet TopAppBar, FAB und Snackbar an. Es hält die Abstände
 * zwischen ihnen selbst ein. Der Adapter gibt nur das innerPadding an den
 * Inhalt weiter.
 *
 * Lernziele
 * - Sie können UiState, Effects und Scaffold in einem Adapter verbinden.
 * - Sie können erklären, wozu collectAsStateWithLifecycle dient.
 */
