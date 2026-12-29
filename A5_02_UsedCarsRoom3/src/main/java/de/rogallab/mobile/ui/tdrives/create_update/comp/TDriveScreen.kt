package de.rogallab.mobile.ui.tdrives.create_update.comp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.tdrives.create_update.TDriveEditorMode
import de.rogallab.mobile.ui.tdrives.create_update.TDriveIntent
import de.rogallab.mobile.ui.tdrives.create_update.TDriveLoadFailure
import de.rogallab.mobile.ui.tdrives.create_update.TDriveUiState
import de.rogallab.mobile.ui.tdrives.create_update.TDriveValidator
import org.koin.compose.koinInject

@Composable
fun TDriveScreen(
   state: TDriveUiState,
   isActiveDestination: Boolean,
   actionsEnabled: Boolean,
   onIntent: (TDriveIntent) -> Unit,
   modifier: Modifier = Modifier,
   validator: TDriveValidator = koinInject(),
) {
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c("<-TDriveScreen", "Composition #${nComp.intValue++}") }

   val form = state.form
   val focusManager = LocalFocusManager.current

   // Neues Formular (neue ID): Kein Feld behält den Fokus, die Tastatur
   // schließt.
   LaunchedEffect(form.id) { focusManager.clearFocus() }

   Box(modifier = modifier) {
      when (val mode = state.mode) {
         TDriveEditorMode.Loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
         )
         is TDriveEditorMode.LoadFailed -> {
            Column(
               modifier = Modifier.align(Alignment.Center).padding(24.dp),
               horizontalAlignment = Alignment.CenterHorizontally,
            ) {
               Text(
                  text = mode.failure.message,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(bottom = 16.dp),
               )
               val retry = mode.failure is TDriveLoadFailure.Failed
               Button(
                  enabled = isActiveDestination,
                  onClick = { onIntent(if (retry) TDriveIntent.RetryLoad else TDriveIntent.Cancel) },
               ) {
                  Text(stringResource(if (retry) R.string.action_retry else R.string.action_back))
               }
            }
         }
         else -> {
            // Die neue ID setzt den lokalen Zustand der Felder zurück.
            key(form.id) {
               Column(
                  modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                     .verticalScroll(rememberScrollState()),
               ) {
                  TDriveContent(
                     form = form,
                     people = state.people,
                     cars = state.cars,
                     validator = validator,
                     onIntent = onIntent,
                     isPeopleLoading = state.isPeopleLoading,
                     peopleLoadFailure = state.peopleLoadFailure,
                     isCarsLoading = state.isCarsLoading,
                     carsLoadFailure = state.carsLoadFailure,
                     modifier = Modifier.fillMaxWidth(),
                  )
                  Row(
                     modifier = Modifier.fillMaxWidth(),
                     horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                  ) {
                     OutlinedButton(
                        onClick = { onIntent(TDriveIntent.Cancel) },
                        enabled = isActiveDestination && state.mode != TDriveEditorMode.Saving,
                     ) {
                        Text(stringResource(R.string.action_cancel))
                     }
                     Button(
                        onClick = { onIntent(TDriveIntent.Save) },
                        enabled = actionsEnabled && form.startInput.isNotEmpty(),
                     ) {
                        Text(stringResource(R.string.action_save))
                     }
                  }
               }
            }

            if (state.mode == TDriveEditorMode.Saving) {
               Box(
                  // Das leere clickable fängt Berührungen während des
                  // Speicherns ab.
                  modifier = Modifier.matchParentSize()
                     .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                     .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                     ),
                  contentAlignment = Alignment.TopCenter,
               ) {
                  CircularProgressIndicator(modifier = Modifier.padding(top = 24.dp).size(64.dp))
               }
            }
         }
      }
   }
}
