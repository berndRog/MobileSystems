package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onNavigateTo: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Persistenten UI-State aus dem ViewModel sammeln.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // Einmalige Effects sammeln und an einfache Callbacks weitergeben.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         is PeopleEffect.NavigateTo -> onNavigateTo(peopleEffect.personId)
      }
   }

   val activity = LocalActivity.current

   Scaffold(
      modifier = modifier.fillMaxSize(),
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
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState, modifier = Modifier.testTag("peopleSnackbarHost"))
         }
      },
      floatingActionButtonPosition = FabPosition.End,
      floatingActionButton = {
         ExtendedFloatingActionButton(
            modifier = Modifier.testTag("peopleCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = {
               Alog.d(tag, "Create new person")
               viewModel.onIntent(PeopleIntent.Create)
            },
            icon = { Icon(imageVector = Icons.Default.Add,
               contentDescription = null) },
            text = { Text(text = stringResource(R.string.action_create)) },
         )
      },
   ) { innerPadding ->

      // Vor Ergebnis oder persistentem Fehler den Ladezustand anzeigen.
      if (peopleUiState.isLoading) {
         Box(
            modifier = Modifier
               .fillMaxSize()
               .padding(innerPadding).consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
         ) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
         }

      }

      else if (loadFailure != null) {
         Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = loadFailure)
            Button(onClick = { viewModel.onIntent(PeopleIntent.RetryLoad) }) {
               Text(text = stringResource(R.string.action_retry))
            }
         }

      // Stateless PeopleScreen anzeigen, auch für eine erfolgreich geladene leere Liste.
      } else {
         val people = peopleUiState.people

         PeopleScreen(
            people = people,
            onDetail = { personId ->
               viewModel.onIntent(PeopleIntent.Detail(personId))
            },
            onDelete = { personId ->
               val person = people.find { it.id == personId }
               if (person != null)
                  viewModel.onIntent(PeopleIntent.Remove(person))
            },
            modifier = Modifier
               .fillMaxSize()
               .padding(innerPadding).consumeWindowInsets(innerPadding)
               .padding(horizontal = 16.dp)
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der PeopleAdapter verbindet PeopleViewModel und PeopleScreen.
 *
 * - Dauerhafter State wird mit collectAsStateWithLifecycle() beobachtet.
 *   Einmalige Effects werden getrennt mit dem generischen EffectHandler
 *   gesammelt.
 * - Ladeanzeige, dauerhafter Ladefehler mit Retry und Liste sind drei
 *   getrennte Darstellungen desselben State.
 *
 * - Der Adapter übersetzt feature-spezifische Effects in einfache Callbacks:
 *
 *      ShowMessage  -> onMessage()
 *      ShowError    -> onError()
 *      NavigateTo   -> onNavigateTo()
 *
 * - Der Adapter besitzt Scaffold, TopAppBar, FAB und aktiven SnackbarHost.
 *   AppNavigation besitzt gemeinsamen Snackbar-Zustand und Controller-Scope.
 *   Material 3 positioniert die Snackbar oberhalb des FAB. Content-Padding wird
 *   einmal angewendet und konsumiert; die Loading-Box dient der Ausrichtung.
 *   Der Adapter führt keine Backstack-Operationen aus.
 *
 * - Der NavigateTo-Callback verbindet den Effect mit der Navigationsebene.
 *   Undo wird erst in A3_05 ergänzt.
 *
 * Lernziele:
 *
 * - State und Effects getrennt verarbeiten.
 * - Funktionen als Parameter zur Entkopplung von UI-Schichten einsetzen.
 * - Einen generischen EffectHandler für unterschiedliche Features verwenden.
 * - Navigation über einen Callback auslösen, ohne sie im Adapter auszuführen.
 */
