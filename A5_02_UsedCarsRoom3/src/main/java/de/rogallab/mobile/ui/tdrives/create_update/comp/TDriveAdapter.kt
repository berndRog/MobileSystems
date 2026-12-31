package de.rogallab.mobile.ui.tdrives.create_update.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.navigationevent.NavigationEventInfo
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.tdrives.create_update.TDriveEditorMode
import de.rogallab.mobile.ui.tdrives.create_update.TDriveEffect
import de.rogallab.mobile.ui.tdrives.create_update.TDriveIntent
import de.rogallab.mobile.ui.tdrives.create_update.TDriveViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TDriveAdapter(
   viewModel: TDriveViewModel,
   snackbarHostState: SnackbarHostState, // State ↓ (Host und Controller gehören der Activity)
   isActiveDestination: Boolean,         // nur aktiver Entry: Eingaben und Meldungen
   onSaved: () -> Unit,                  // Event ↑ (AppNavigation schließt den Visit)
   onCancelled: () -> Unit,              // Event ↑ (ohne Meldung)
   onError: (String) -> Unit,            // Event ↑ (Fehler an die Snackbar)
) {
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c("<-TDriveAdapter", "Composition #${nComp.intValue++}") }

   // sammelt nur, solange die App sichtbar ist
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Back nur beim Speichern sperren: sonst schlösse Back vor Ende des Write
   NavigationBackHandler(
      state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
      isBackEnabled = isActiveDestination && state.mode == TDriveEditorMode.Saving,
      onBackCompleted = {},
   )
   // sammelt Effects: jeder kommt genau einmal an
   EffectHandler(viewModel.effects) { effect ->
      when (effect) {
         TDriveEffect.Saved -> onSaved()
         TDriveEffect.Cancelled -> onCancelled()
         is TDriveEffect.ShowError -> onError(effect.message)
      }
   }

   // Sperre an einer Stelle: TopAppBar = Screen
   val actionsEnabled = isActiveDestination && state.mode == TDriveEditorMode.Ready
   // nach Ladefehler: Pfeil führt nur zurück
   val hasLoadFailed = state.mode is TDriveEditorMode.LoadFailed

   Scaffold(
      modifier = Modifier.fillMaxSize().imePadding(), // Tastatur verkleinert den Scaffold
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
         TopAppBar(
            title = {
               // Titel: Anlegen (Create) oder Ändern (Update)
               val title = if (state.isNew) R.string.tdrive_create else R.string.tdrive_update
               Text(stringResource(title))
            },
            // Pfeil-Zurück speichert und schließt (wie viele Apps); Cancel ohne Speichern
            navigationIcon = {
               IconButton(
                  enabled = actionsEnabled || isActiveDestination && hasLoadFailed,
                  onClick = {
                     val intent = if (hasLoadFailed) TDriveIntent.Cancel else TDriveIntent.Save
                     viewModel.onIntent(intent)
                  },
               ) {
                  val action = if (hasLoadFailed) R.string.action_back else R.string.action_save
                  Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(action))
               }
            },
         )
      },
      snackbarHost = { // nur aktiver Entry: Meldung sonst doppelt
         if (isActiveDestination) {
            val tDriveId = state.form.id.takeUnless { state.isNew }
            SnackbarHost(
               hostState = snackbarHostState,
               modifier = Modifier.testTag("tDriveSnackbarHost:$tDriveId"),
            )
         }
      },
   ) { innerPadding ->
      val contentModifier = Modifier
         .fillMaxSize()
         .padding(innerPadding)
         .consumeWindowInsets(innerPadding) // Insets nicht doppelt rechnen

      TDriveScreen(
         state = state,
         isActiveDestination = isActiveDestination,
         actionsEnabled = actionsEnabled,
         onIntent = viewModel::onIntent,
         modifier = contentModifier,
      )
   }
}
