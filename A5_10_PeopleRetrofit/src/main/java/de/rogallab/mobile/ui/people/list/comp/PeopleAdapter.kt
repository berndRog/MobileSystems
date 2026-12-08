package de.rogallab.mobile.ui.people.list.comp

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.Composable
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

/**
 * Connects list rendering state and typed effects to the screen and host callbacks.
 * The host owns navigation and the shared Snackbar; persistence stays in the ViewModel/use case.
 */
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

   // Pause this state collection with the lifecycle; the ViewModel retains its
   // state and independently owns the list observation job.
   val peopleUiState: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()
   val loadFailure = peopleUiState.loadFailure

   // Collect transient effects through LaunchedEffect while composed. Forward them
   // to the host instead of storing navigation or Snackbar requests in UiState.
   EffectHandler(viewModel.effects) { peopleEffect ->
      when (peopleEffect) {
         is PeopleEffect.ShowMessage -> onMessage(peopleEffect.message)
         is PeopleEffect.ShowError -> onError(peopleEffect.message)
         // The host shows the action Snackbar; only its action sends ConfirmRemove back.
         is PeopleEffect.ConfirmRemove -> onConfirmRemove(
            peopleEffect.message,
            peopleEffect.actionLabel,
            peopleEffect.personId,
         )
         is PeopleEffect.NavigateTo -> onNavigateTo(peopleEffect.personId)
      }
   }

   val activity = LocalActivity.current

   Column(
      modifier = modifier.fillMaxSize().background(colorScheme.surface),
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
      // Overlay the FAB at Scaffold's original end/bottom margin.
      Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
         // Render one durable state branch. Load errors offer Retry rather than
         // generating an additional one-time error Snackbar.
         if (peopleUiState.isLoading) {
            CircularProgressIndicator(
               modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
            )
         }
         else if (loadFailure != null) {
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
         }
         else {
            // The stateless list emits ids; translate them to intents, not database calls.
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
            modifier = Modifier
               .align(Alignment.BottomEnd)
               .padding(16.dp)
               .testTag("peopleCreateFab"),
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
 * - Der PeopleAdapter verbindet PeopleViewModel und PeopleScreen. TopAppBar
 *   und gewichtete Content-Box liegen direkt in einer Column statt im Scaffold.
 * - Der FAB liegt über dem Content mit unverändertem Randabstand von 16 dp.
 *   Die Systemleisten-Abstände werden ausschließlich in AppNavigation angewendet.
 * - TopAppBar und FAB gehören zum stateful Adapter; der PeopleScreen
 *   bleibt zustandslos und enthält nur die eigentliche Liste.
 * - AppNavigation besitzt den einzigen SnackbarHost für alle Ziele.
 * - Ladefehler bleiben im State sichtbar und bieten RetryLoad an.
 * - Lifecycle-bezogene State-Collection und komponierter EffectHandler haben
 *   unterschiedliche Aufgaben und steuern nicht pauschal alle ViewModel-Jobs.
 * - Intents transportieren Benutzeraktionen zurück zum ViewModel. Eine
 *   Löschbestätigung durchläuft ViewModel, Adapter, Host-Snackbar und deren
 *   Action-Callback, bevor ConfirmRemove die eigentliche Löschung startet.
 */
