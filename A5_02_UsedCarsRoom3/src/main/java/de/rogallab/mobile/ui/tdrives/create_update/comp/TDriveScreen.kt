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
   state: TDriveUiState,                      // State ↓ (Formular, Modus)
   isActiveDestination: Boolean,              // nur aktiver Entry reagiert (Animation zeigt zwei)
   actionsEnabled: Boolean,                   // Sperre an einer Stelle: TopAppBar = Screen
   onIntent: (TDriveIntent) -> Unit,          // Event ↑ (jede Aktion als Intent)
   modifier: Modifier = Modifier,
   validator: TDriveValidator = koinInject(), // Anzeige; ViewModel prüft vor Save erneut
) {
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c("<-TDriveScreen", "Composition #${nComp.intValue++}") }

   val form = state.form
   val focusManager = LocalFocusManager.current

   // neue ID: Fokus weg, Tastatur zu (Fokus ist UI-State, nicht im ViewModel)
   LaunchedEffect(form.id) { focusManager.clearFocus() }

   // Box statt Column: Overlay beim Speichern
   Box(modifier = modifier) {
      // nur der Modus entscheidet: keine widersprüchlichen Flags
      when (val mode = state.mode) {
         // kein leeres Formular vor dem Laden
         TDriveEditorMode.Loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.TopCenter).size(64.dp),
         )
         // Meldung statt Formular; Fehler steckt im Modus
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
               // NotFound: Retry hilft nicht, Button führt zurück
               val retry = mode.failure is TDriveLoadFailure.Failed
               Button(
                  enabled = isActiveDestination, // Entry im Schließen: Klick wirkungslos
                  onClick = { onIntent(if (retry) TDriveIntent.RetryLoad else TDriveIntent.Cancel) },
               ) {
                  Text(stringResource(if (retry) R.string.action_retry else R.string.action_back))
               }
            }
         }
         // Ready, Saving: Formular bleibt sichtbar
         else -> {
            // neue ID: Felder vergessen alte Meldungen (rememberSaveable)
            key(form.id) {
               Column(
                  // scrollbar: mit Tastatur passt nicht alles auf den Screen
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
                     // Cancel, nur nicht beim Speichern: Ergebnis wäre offen
                     OutlinedButton(
                        onClick = { onIntent(TDriveIntent.Cancel) },
                        enabled = isActiveDestination && state.mode != TDriveEditorMode.Saving,
                     ) {
                        Text(stringResource(R.string.action_cancel))
                     }
                     // nur Ready + Startzeit; die Prüfung macht das ViewModel
                     Button(
                        onClick = { onIntent(TDriveIntent.Save) },
                        enabled = actionsEnabled && form.startInput.isNotEmpty(),
                     ) {
                        Text(stringResource(R.string.action_save))
                     }
                  }
               }
            }

            // Overlay sperrt alles auf einmal (statt enabled je Feld), halbtransparent
            if (state.mode == TDriveEditorMode.Saving) {
               Box(
                  modifier = Modifier.matchParentSize()
                     .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                     .clickable( // leeres clickable fängt Berührungen ab
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, // keine Schaltfläche: kein Ripple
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
