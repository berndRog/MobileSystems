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
   state: TDrivesUiState,
   onRetry: () -> Unit,
   onUpdate: (String) -> Unit,
   onRemove: (String) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-TDrivesScreen"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val loadFailure = state.loadFailure
   // Ein Fehler bleibt auch während Retry sichtbar. Die große Ladeanzeige
   // erscheint nur bei leerer Liste. Sonst bleibt die Liste beim Neuladen
   // stehen und behält ihre Scrollposition.
   if (loadFailure != null) {
      Column(
         modifier = modifier.padding(24.dp),
         verticalArrangement = Arrangement.Center,
         horizontalAlignment = Alignment.CenterHorizontally,
      ) {
         Text(text = loadFailure)
         Button(
            enabled = !state.isLoading,
            onClick = { onRetry() },
         ) {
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
      Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
         CircularProgressIndicator(modifier = Modifier.size(64.dp))
      }
   }
   else {
      LazyColumn(
         modifier = modifier.padding(horizontal = 16.dp),
         // Der Abstand hält die letzte Zeile über dem FAB frei.
         contentPadding = PaddingValues(bottom = 96.dp),
         verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
         items(
            items = state.listItems,
            // Mit der ID erkennt Compose eine Zeile auch nach neuer Sortierung.
            key = { item: TDriveListItem -> item.id },
         ) { item ->

            // Wischen nach rechts öffnet die Probefahrt. Wischen nach links
            // fragt vor dem Löschen nach.
            SwipeCard(
               onOpen = { onUpdate(item.id) },
               onRemove = { onRemove(item.id) },
               openContentDescription = stringResource(R.string.tdrive_update),
               deleteContentDescription = stringResource(R.string.action_delete),
               modifier = Modifier.animateItem(),
            ) {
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
