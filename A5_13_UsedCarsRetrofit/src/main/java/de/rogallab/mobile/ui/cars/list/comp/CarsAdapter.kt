package de.rogallab.mobile.ui.cars.list.comp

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
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.cars.list.CarsIntent
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.navigation.topLevelKeys

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarsAdapter(
   viewModel: CarsViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   selectedTopLevel: TopLevelKey,
   onTopLevelSelected: (TopLevelKey) -> Unit,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onConfirmRemove: (String, String, String) -> Unit,
   onNavigateTo: (String?) -> Unit,
) {
   val carsUiState by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lazyListState = rememberLazyListState()
   val loadFailure = carsUiState.loadFailure

   // REST liefert keine Änderungen von selbst. Die Liste lädt neu, sobald
   // sie aktiv wird, auch nach der Rückkehr aus dem Editor.
   LaunchedEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(CarsIntent.Read)
   }

   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         is CarsEffect.ShowMessage -> onMessage(effect.message)
         is CarsEffect.ShowError -> onError(effect.message)
         is CarsEffect.ConfirmRemove -> onConfirmRemove(
            effect.message,
            effect.actionLabel,
            effect.carId,
         )
         is CarsEffect.NavigateTo -> onNavigateTo(effect.carId)
      }
   }

   Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
         TopAppBar(
            title = { Text(stringResource(R.string.cars_title)) })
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
            modifier = Modifier.testTag("carsCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(CarsIntent.Create)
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
               enabled = !carsUiState.isLoading,
               onClick = { viewModel.onIntent(CarsIntent.RetryLoad) },
            ) {
               if (carsUiState.isLoading) {
                  CircularProgressIndicator(
                     modifier = Modifier.size(20.dp),
                     strokeWidth = 2.dp,
                  )
               } else {
                  Text(text = stringResource(R.string.action_retry))
               }
            }
         }
      } else if (carsUiState.isLoading && carsUiState.listItems.isEmpty()) {
         Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
         }
      } else {
         CarsScreen(
            carsUiState = carsUiState,
            lazyListState = lazyListState,
            onIntent = viewModel::onIntent,
            modifier = contentModifier,
         )
      }
   }
}
