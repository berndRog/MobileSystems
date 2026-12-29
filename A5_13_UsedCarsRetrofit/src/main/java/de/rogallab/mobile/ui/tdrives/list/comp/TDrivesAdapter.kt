package de.rogallab.mobile.ui.tdrives.list.comp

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.shared.ui.navigation.multiple.AppBottomNavigation
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import de.rogallab.mobile.ui.tdrives.list.TDrivesEffect
import de.rogallab.mobile.ui.tdrives.list.TDrivesIntent
import de.rogallab.mobile.ui.tdrives.list.TDrivesUiState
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
   modifier: Modifier = Modifier,
) {
   val tag = "<-TDrivesAdapter"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist.
   val tDrivesUiState: TDrivesUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()

   // REST liefert keine Änderungen von selbst. Die Liste lädt neu, sobald
   // sie aktiv wird, auch nach der Rückkehr aus dem Editor.
   LaunchedEffect(viewModel, isActiveDestination) {
      if (isActiveDestination) viewModel.onIntent(TDrivesIntent.Read)
   }

   // AppNavigation hält Snackbar und Navigator. Deshalb gibt der Adapter die
   // Effects über Callbacks weiter.
   EffectHandler(viewModel.effects) { tDrivesEffect ->
      when (tDrivesEffect) {
         is TDrivesEffect.ShowMessage -> onMessage(tDrivesEffect.message)
         is TDrivesEffect.ShowError -> onError(tDrivesEffect.message)
         is TDrivesEffect.ConfirmRemove -> onConfirmRemove(
            tDrivesEffect.message,
            tDrivesEffect.actionLabel,
            tDrivesEffect.tDriveId,
         )
         is TDrivesEffect.NavigateTo -> onNavigateTo(tDrivesEffect.tDriveId)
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
            title = { Text(text = stringResource(R.string.tdrives_list)) }
         )
      },
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.testTag("tDrivesSnackbarHost"))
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
            modifier = Modifier
               .testTag("tDrivesCreateFab"),
            containerColor = colorScheme.secondary,
            onClick = { viewModel.onIntent(TDrivesIntent.Create) },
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
         .padding(innerPadding).consumeWindowInsets(innerPadding)
      TDrivesScreen(
         state = tDrivesUiState,
         onRetry = { viewModel.onIntent(TDrivesIntent.RetryLoad) },
         onUpdate = { viewModel.onIntent(TDrivesIntent.Update(it)) },
         onRemove = { viewModel.onIntent(TDrivesIntent.RequestRemove(it)) },
         modifier = contentModifier,
      )
   }
}
