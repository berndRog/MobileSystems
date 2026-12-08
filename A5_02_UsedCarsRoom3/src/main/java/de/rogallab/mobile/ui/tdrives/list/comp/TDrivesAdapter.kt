package de.rogallab.mobile.ui.tdrives.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.tdrives.list.TDrivesEffect
import de.rogallab.mobile.ui.tdrives.list.TDrivesIntent
import de.rogallab.mobile.ui.tdrives.list.TDrivesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TDrivesAdapter(
   viewModel: TDrivesViewModel,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
) {
   val tDrivesUiState by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lazyListState = rememberLazyListState()
   val loadFailure = tDrivesUiState.loadFailure

   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is TDrivesEffect.ShowMessage -> onMessage(effect.message)
         is TDrivesEffect.ShowError -> onError(effect.message)
         is TDrivesEffect.ConfirmRemove -> onConfirmRemove(
            effect.message,
            effect.actionLabel,
            effect.tDriveId,
         )
         is TDrivesEffect.NavigateTo -> onNavigateTo(effect.tDriveId)
      }
   }

   // AppNavigation owns system insets and the bottom navigation bar.
   Column(
      modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
   ) {
      TopAppBar(
         windowInsets = WindowInsets(0),
         title = { Text(stringResource(R.string.test_drives_title)) })
      Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
         if (tDrivesUiState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.TopCenter).size(64.dp))
         }
         else if (loadFailure != null) {
            Column(
               modifier = Modifier.fillMaxSize().padding(24.dp),
               verticalArrangement = Arrangement.Center,
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               Text(text = loadFailure)
               Button(onClick = { viewModel.onIntent(TDrivesIntent.RetryLoad) }) {
                  Text(stringResource(R.string.action_retry))
               }
            }
         }
         else {
            TDrivesScreen(
               tDrivesUiState = tDrivesUiState,
               lazyListState = lazyListState,
               onIntent = viewModel::onIntent,
               modifier = Modifier
                  .fillMaxSize(),
            )
         }
         ExtendedFloatingActionButton(
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("tDrivesCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(TDrivesIntent.Create) },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.action_create)) },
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
