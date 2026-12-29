package de.rogallab.mobile.ui.people.list.comp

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
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.SwipeCard
import de.rogallab.mobile.ui.people.list.PeopleUiState

@Composable
fun PeopleScreen(
   state: PeopleUiState,
   onRetry: () -> Unit,
   onUpdate: (String) -> Unit,
   onRemove: (String) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleScreen"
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
            key = { item: PersonListItem -> item.id },
         ) { item ->

            // Wischen nach rechts öffnet die Person. Wischen nach links fragt
            // vor dem Löschen nach.
            SwipeCard(
               onOpen = { onUpdate(item.id) },
               onRemove = { onRemove(item.id) },
               openContentDescription = stringResource(R.string.person_update),
               deleteContentDescription = stringResource(R.string.action_delete),
               modifier = Modifier.animateItem(),
            ) {
               PersonCard(
                  fullName = item.fullName,
                  email = item.email,
                  phone = item.phone,
                  imagePath = item.imagePath,
               )
            }
         }
      }
   }
}

/*
 * Didaktik
 * SwipeCard kommt aus Shared. Sie erkennt die Geste und zeigt während des
 * Wischens Farbe und Symbol. Was die Geste bedeutet, weiß sie nicht. Den Inhalt
 * der Karte erhält sie als Lambda. Deshalb passt sie auch zu anderen Listen.
 *
 * Der Screen gibt beide Gesten nur über Callbacks weiter. Er löscht nichts. Die
 * Karte springt nach der Geste zurück. Die Zeile verschwindet erst, wenn der
 * Server eine neue Liste liefert. animateItem zeigt die Änderung als Bewegung.
 *
 * LazyColumn erzeugt nur die sichtbaren Zeilen. Auch lange Listen bleiben
 * dadurch flüssig. Die ID dient als stabiler Key. Compose erkennt damit eine
 * Zeile wieder, wenn sich die Liste ändert.
 *
 * Lernziele
 * - Sie können Zeilen einer Liste mit SwipeCard um Gesten ergänzen.
 * - Sie können eine Geste als Callback weitergeben.
 * - Sie können begründen, wozu eine LazyColumn stabile Keys braucht.
 */
