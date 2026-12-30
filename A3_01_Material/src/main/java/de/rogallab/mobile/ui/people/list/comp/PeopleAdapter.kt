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
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.ui.people.list.PeopleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleAdapter(
   viewModel: PeopleViewModel,
) {
   val tag = "<-PeopleAdapter"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist. Das
   // ViewModel beobachtet Room unabhängig davon.
   val state: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Die Liste ist der einzige Screen. Exit beendet deshalb die Activity.
   val activity = LocalActivity.current

   Scaffold(
      containerColor = colorScheme.surface,
      topBar = {
         TopAppBar(
            navigationIcon = {
               IconButton(
                  onClick = {
                     Alog.d(tag, "Exit Application")
                     activity?.finish()
                  }
               ) {
                  Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                     contentDescription = "Exit")
               }
            },
            title = { Text(text = stringResource(R.string.people_list)) }
         )
      },
      floatingActionButton = {
         ExtendedFloatingActionButton(
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create) },
            // Der Text beschreibt die Aktion schon. Das Icon braucht deshalb
            // keine eigene Beschreibung für den Screenreader.
            icon = {
               Icon(imageVector = Icons.Default.Add, contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create)) },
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
      PeopleScreen(
         state = state,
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
 * Der Adapter ruft den Screen in jedem Zustand auf. Ob der Screen Laden,
 * Fehler oder Liste zeigt, entscheidet er selbst anhand des UiState. Die
 * ganze Darstellung liegt so an einer Stelle.
 *
 * Der UiState wird nur gesammelt, solange die App sichtbar ist. Das spart
 * Arbeit im Hintergrund. Das ViewModel beobachtet Room trotzdem weiter. Beim
 * Zurückkehren ist die Liste deshalb sofort aktuell.
 *
 * Das Scaffold ordnet TopAppBar, FAB und Liste an. Der Adapter gibt nur das
 * innerPadding an den Inhalt weiter.
 *
 * Lernziele
 * - Sie können UiState und Scaffold in einem Adapter verbinden.
 * - Sie können erklären, wozu collectAsStateWithLifecycle dient.
 * - Sie können begründen, warum der Screen und nicht der Adapter die
 *   Zustände Laden, Fehler und Liste unterscheidet.
 */