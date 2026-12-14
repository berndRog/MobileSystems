package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.ui.people.list.PeopleViewModel

// Verbindet den Listen-UiState und die typisierten Effects mit Screen
// und Host-Callbacks.
// AppNavigation hält den gemeinsamen Snackbar-Zustand.
// Der Adapter stellt das Scaffold bereit.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleAdapter(
   viewModel: PeopleViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Lifecycle steuert die Collection des UiState.
   // Der Request gehört zum ViewModel.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // Die aktive Liste sendet Read. Beim Verlassen oder Entfernen aus der
   // Composition sendet sie CancelRead.
   DisposableEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(PeopleIntent.Read)
      onDispose {
         if (isActiveDestination) viewModel.onIntent(PeopleIntent.CancelRead)
      }
   }

   // EffectHandler sammelt Effects während der Composition.
   // Der Adapter gibt Meldungs- und Navigationsanforderungen
   // an den Host weiter.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         // Der Host zeigt die Bestätigung an. Nur die Snackbar-Aktion
         // sendet ConfirmRemove zurück.
         is PeopleEffect.ConfirmRemove -> onConfirmRemove(
            peopleEffect.message,
            peopleEffect.actionLabel,
            peopleEffect.personId,
         )
         is PeopleEffect.NavigateTo -> onNavigateTo(peopleEffect.personId)
      }
   }

   val activity = LocalActivity.current

   Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = colorScheme.surface,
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
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("peopleSnackbarHost"))
         }
      },
      floatingActionButton = {
         ExtendedFloatingActionButton(
            modifier = Modifier
               .testTag("peopleCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create) },
            icon = {
               Icon(imageVector = Icons.Default.Add,
                  contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create)) },
         )
      },
   ) { innerPadding ->
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding).consumeWindowInsets(innerPadding)
      if (peopleUiState.isLoading) {
         Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
         }
      } else if (loadFailure != null) {
         Column(
            modifier = contentModifier.padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = loadFailure)
            Button(onClick = { viewModel.onIntent(PeopleIntent.RetryLoad) }) {
               Text(text = stringResource(R.string.action_retry))
            }
         }
      } else {
         PeopleScreen(
            people = peopleUiState.listItems,
            onDetail = { viewModel.onIntent(PeopleIntent.Detail(it)) },
            onDelete = { viewModel.onIntent(PeopleIntent.RequestRemove(it)) },
            modifier = contentModifier.padding(horizontal = 16.dp),
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Adapter sammelt Zustand passend zum Lifecycle und bindet
 * ihn an das Layout. Er übergibt dem Screen Werte und Callbacks.
 * So kann der Screen ohne ViewModel dargestellt werden.
 * AppNavigation koordiniert Snackbar und Navigation über Zielwechsel.
 *
 * Lernziele
 * - State Hoisting an der Schnittstelle zwischen ViewModel,
 *    Adapter und Screen erklären.
 * - Listenaktivierung von Recomposition und abgebrochenem
 *    Predictive Back unterscheiden.
 * - Snackbar-Anforderung und bestätigten Lösch-Intent als getrennte
 *    Ereignisse verfolgen.
 */
