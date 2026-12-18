package de.rogallab.mobile.ui.tdrives.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.navigation.multiple.AppBottomNavigation
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.tdrives.list.TDrivesEffect
import de.rogallab.mobile.ui.tdrives.list.TDrivesIntent
import de.rogallab.mobile.ui.tdrives.list.TDrivesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TDrivesAdapter(
   viewModel: TDrivesViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   selectedTopLevel: TopLevelKey,
   onTopLevelSelected: (TopLevelKey) -> Unit,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
) {
   val tDrivesUiState by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lazyListState = rememberLazyListState()
   val loadFailure = tDrivesUiState.loadFailure

   // REST liefert keine Änderungen von selbst. Die Liste lädt neu, sobald
   // sie aktiv wird, auch nach der Rückkehr aus dem Editor.
   LaunchedEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(TDrivesIntent.Read)
   }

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

   Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
         TopAppBar(
            title = { Text(stringResource(R.string.test_drives_title)) })
      },
      snackbarHost = {
         // Während einer Animation sind zwei Entries sichtbar. Nur der aktive
         // zeigt die Snackbar.
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState, modifier = Modifier.testTag("snackbarHost"))
         }
      },
      bottomBar = {
         AppBottomNavigation(
            topLevelKeys = topLevelKeys,
            selectedTopLevel = selectedTopLevel,
            onTopLevelSelected = onTopLevelSelected,
         )
      },
      floatingActionButton = {
         ExtendedFloatingActionButton(
            modifier = Modifier.testTag("tDrivesCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(TDrivesIntent.Create)
            },
            icon = { Icon(Icons.Default.Add, contentDescription = null)
            },
            text = { Text(stringResource(R.string.action_create))
            },
         )
      },
   ) { innerPadding ->
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
      // zweites Mal einrechnet.
      val contentModifier = Modifier.fillMaxSize()
         .padding(innerPadding).consumeWindowInsets(innerPadding)
      // Ein Fehler bleibt auch während Retry sichtbar. Die große Ladeanzeige
      // erscheint nur bei leerer Liste. Sonst bleibt die Liste beim Neuladen
      // stehen und behält ihre Scrollposition.
      if (loadFailure != null) {
         Column(
            modifier = contentModifier.padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Text(text = loadFailure)
            Button(
               enabled = !tDrivesUiState.isLoading,
               onClick = { viewModel.onIntent(TDrivesIntent.RetryLoad) },
            ) {
               if (tDrivesUiState.isLoading) {
                  CircularProgressIndicator(
                     modifier = Modifier.size(20.dp),
                     strokeWidth = 2.dp,
                  )
               } else {
                  Text(text = stringResource(R.string.action_retry))
               }
            }
         }
      } else if (tDrivesUiState.isLoading && tDrivesUiState.listItems.isEmpty()) {
         Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
         }
      } else {
         TDrivesScreen(
            tDrivesUiState = tDrivesUiState,
            lazyListState = lazyListState,
            onIntent = viewModel::onIntent,
            modifier = contentModifier,
         )
      }
   }
}
