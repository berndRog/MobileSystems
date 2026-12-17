package de.rogallab.mobile.ui.tdrives.input_detail.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.common.EditorMode
import de.rogallab.mobile.ui.tdrives.input_detail.TDriveEffect
import de.rogallab.mobile.ui.tdrives.input_detail.TDriveIntent
import de.rogallab.mobile.ui.tdrives.input_detail.TDriveViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TDriveAdapter(
   viewModel: TDriveViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onSaved: () -> Unit,
   onCancelled: () -> Unit,
   onError: (String) -> Unit,
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-TDriveAdapter", "Composition #${nComp.intValue++}") }

   val state by viewModel.stateFlow.collectAsStateWithLifecycle()
   val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

   // Der Handler bleibt beim Speichern aktiv. Sonst würde Back den Visit vor
   // dem Ende des Write schließen.
   NavigationBackHandler(
      state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
      isBackEnabled = isActiveDestination && lifecycle.isAtLeast(Lifecycle.State.RESUMED),
      onBackCompleted = { viewModel.onIntent(TDriveIntent.Cancel) },
   )
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         TDriveEffect.Saved -> onSaved()
         TDriveEffect.Cancelled -> onCancelled()
         is TDriveEffect.ShowError -> onError(effect.message)
      }
   }

   val actionsEnabled = isActiveDestination && state.mode == EditorMode.Ready
   val failure = state.loadFailure

   Scaffold(
      modifier = Modifier.fillMaxSize().imePadding(),
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
         TopAppBar(
            title = {
               val title = if (state.isNew) R.string.test_drive_create_title
                  else R.string.test_drive_edit_title
               Text(stringResource(title))
            },
            navigationIcon = {
               IconButton(
                  enabled = actionsEnabled || isActiveDestination && failure != null,
                  onClick = {
                     val intent = if (failure == null) TDriveIntent.Save else TDriveIntent.Cancel
                     viewModel.onIntent(intent)
                  },
               ) {
                  val action = if (failure == null) R.string.action_save else R.string.action_back
                  Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(action))
               }
            },
         )
      },
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(
               hostState = snackbarHostState,
               modifier = Modifier.testTag("snackbarHost"),
            )
         }
      },
   ) { padding ->
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein
      // zweites Mal einrechnet.
      TDriveScreen(
         state = state,
         isActiveDestination = isActiveDestination,
         actionsEnabled = actionsEnabled,
         onIntent = viewModel::onIntent,
         modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
      )
   }
}
