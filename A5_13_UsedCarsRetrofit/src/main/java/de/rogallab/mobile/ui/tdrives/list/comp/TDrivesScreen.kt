package de.rogallab.mobile.ui.tdrives.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.SwipeCard
import de.rogallab.mobile.ui.tdrives.list.TDrivesUiState

@Composable
fun TDrivesScreen(
   state: TDrivesUiState,      // State ↓ (Liste, Laden, Fehler)
   onRetry: () -> Unit,        // Event ↑
   onUpdate: (String) -> Unit, // Event ↑ (ID)
   onRemove: (String) -> Unit, // Event ↑ (ID)
   modifier: Modifier = Modifier,
) {
   val tag = "<-TDrivesScreen"
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val loadFailure = state.loadFailure
   // Fehler zuerst: bleibt auch während Retry sichtbar
   if (loadFailure != null) {
      // Fehler ist State: bleibt bis zum Erfolg (Snackbar wäre bald weg)
      Column(
         modifier = modifier.padding(24.dp),
         verticalArrangement = Arrangement.Center,
         horizontalAlignment = Alignment.CenterHorizontally,
      ) {
         Text(text = loadFailure)
         // beim Abruf: Fortschritt im Button, gesperrt
         Button(
            enabled = !state.isLoading,
            onClick = { onRetry() },
         ) {
            // erste Liste fehlt noch: leer sähe aus wie „keine Probefahrten“
            if (state.isLoading) {
               CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
               )
            } else {
               Text(text = stringResource(R.string.action_retry))
            }
         }
      }
   } else if (state.isLoading && state.listItems.isEmpty()) {
      // erstes Laden ohne Liste; beim Neuladen bleibt die alte Liste sichtbar
      Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
         CircularProgressIndicator(modifier = Modifier.size(64.dp))
      }
   }
   // Daten da: alle Probefahrten, auch eine leere Liste
   else {
      LazyColumn(
         modifier = modifier.padding(horizontal = 16.dp),
         contentPadding = PaddingValues(bottom = 96.dp), // letzte Zeile über dem FAB
         verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
         items(
            items = state.listItems,
            // Zeile bleibt erkennbar, auch nach Sortierung
            key = { item: TDriveListItem -> item.id },
         ) { item ->

            // rechts: öffnen, links: Rückfrage vor dem Löschen
            SwipeCard(
               onOpen = { onUpdate(item.id) },
               onRemove = { onRemove(item.id) },
               // Texte für die Swipe-Icons: Shared kennt keine App-Texte
               openContentDescription = stringResource(R.string.tdrive_update),
               deleteContentDescription = stringResource(R.string.action_delete),
               modifier = Modifier.animateItem(), // übrige Zeilen rücken sichtbar nach
            ) {
               // nur Daten; Gesten liegen in SwipeCard
               TDriveCard(
                  driverFullName = item.driverFullName,
                  carDisplayName = item.carDisplayName,
                  start = item.start,
                  isCompleted = item.isCompleted,
               )
            }
         }
      }
   }
}
