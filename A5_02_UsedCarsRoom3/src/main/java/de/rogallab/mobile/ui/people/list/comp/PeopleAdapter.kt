package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleAdapter"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         is PeopleEffect.ConfirmRemove -> onConfirmRemove(
            peopleEffect.message,
            peopleEffect.actionLabel,
            peopleEffect.personId,
         )

         is PeopleEffect.NavigateTo -> onNavigateTo(peopleEffect.personId)
      }
   }

   var activity = LocalActivity.current

   // AppNavigation owns system insets and the bottom navigation bar.
   Column(
      modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
   ) {
      TopAppBar(
         windowInsets = WindowInsets(0),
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
      Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
         if (peopleUiState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.TopCenter).size(64.dp))
         } else if (loadFailure != null) {
            Column(
               modifier = Modifier.fillMaxSize().padding(24.dp),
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
               onDetail = { personId ->
                  viewModel.onIntent(PeopleIntent.Detail(personId))
               },
               onDelete = { personId ->
                  viewModel.onIntent(PeopleIntent.RequestRemove(personId))
               },
               modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 16.dp),
            )
         }
         ExtendedFloatingActionButton(
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("peopleCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(PeopleIntent.Create) },
            icon = {
               Icon(imageVector = Icons.Default.Add,
                  contentDescription = null)
            },
            text = { Text(text = stringResource(R.string.action_create)) },
         )
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigation besitzt das einzige Scaffold, BottomNavigation und SnackbarHost.
 * Der Adapter verbindet ViewModel, Effects und Benutzeraktionen mit dem Screen.
 * TopAppBar und FAB liegen in Column und gewichteter Content-Box.
 * System-Inset-Padding wird nur im Navigations-Scaffold angewendet und konsumiert.
 * Der FAB liegt mit 16 dp Randabstand oberhalb der BottomNavigation.
 * Zusätzliche Navigationsbereiche benötigen keine eigenen Scaffolds.
 */
