package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.SwipeCard
import de.rogallab.mobile.shared.ui.undo.ScrollToItemIfNotVisible
import de.rogallab.mobile.ui.people.list.PeopleUiState

@Composable
fun PeopleScreen(
   state: PeopleUiState,         // State ↓ (Liste, Laden, Fehler)
   onRetry: () -> Unit,          // Event ↑
   onUpdate: (String) -> Unit,   // Event ↑ (ID)
   onRemove: (String) -> Unit,   // Event ↑ (ID)
   onRestoreHandled: () -> Unit, // Event ↑ (gescrollt: nicht erneut scrollen)
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleScreen"
   val nComp = remember { mutableIntStateOf(1) } // zählt Recompositions (Logcat)
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val loadFailure = state.loadFailure
   // erste Liste fehlt noch: leer sähe aus wie „keine Personen“
   if (state.isLoading) {
      Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
         CircularProgressIndicator(modifier = Modifier.size(64.dp))
      }
   } else if (loadFailure != null) {
      // Fehler ist State: bleibt bis zum Erfolg (Snackbar wäre bald weg)
      Column(
         modifier = modifier.padding(24.dp),
         verticalArrangement = Arrangement.Center,
         horizontalAlignment = Alignment.CenterHorizontally,
      ) {
         Text(text = loadFailure)
         // neuer Ladeversuch
         Button(onClick = { onRetry() }) {
            Text(text = stringResource(R.string.action_retry))
         }
      }
   }
   // Daten da: alle Personen, auch eine leere Liste
   else {
      val listState = rememberLazyListState() // nach Undo: zur Zeile scrollen, falls unsichtbar
      ScrollToItemIfNotVisible(
         listState = listState,
         targetKey = state.restoredPersonId,
         items = state.people,
         keyOf = Person::id,
         onHandled = onRestoreHandled,
      )

      LazyColumn(
         state = listState,
         modifier = modifier.padding(horizontal = 16.dp),
         contentPadding = PaddingValues(bottom = 96.dp), // letzte Zeile über dem FAB
         verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
         items(
            items = state.people,
            key = { person: Person -> person.id }, // Zeile bleibt erkennbar, auch nach Sortierung
         ) { person ->

            // rechts: öffnen, links: ausblenden mit Undo
            SwipeCard(
               onOpen = { onUpdate(person.id) },
               onRemove = { onRemove(person.id) },
               // Texte für die Swipe-Icons: Shared kennt keine App-Texte
               openContentDescription = stringResource(R.string.person_update),
               deleteContentDescription = stringResource(R.string.action_delete),
               modifier = Modifier.animateItem(), // übrige Zeilen rücken sichtbar nach
            ) {
               // nur Daten; Gesten liegen in SwipeCard
               PersonCard(
                  firstName = person.firstName,
                  lastName = person.lastName,
                  email = person.email,
                  phone = person.phone,
                  imagePath = person.imagePath,
               )
            }
         }
      }
   }
}

/*
 * Didaktik
 * Der Screen gibt beide Gesten nur über Callbacks weiter. Er weiß nicht, ob
 * eine Person gelöscht oder nur ausgeblendet ist. Er zeigt die Liste aus dem
 * UiState.
 *
 * animateItem zeigt das Verschwinden und das Zurückkehren einer Zeile als
 * Bewegung. Dafür braucht jede Zeile einen stabilen Key. Mit der Position als
 * Key würde Compose nach Undo die falsche Zeile bewegen.
 *
 * ScrollToItemIfNotVisible kommt aus Shared. Es scrollt nur, wenn die Zeile
 * nicht zu sehen ist. Danach ruft es onRestoreHandled auf.
 *
 * Lernziele
 * - Sie können eine Änderung der Liste mit animateItem sichtbar machen.
 * - Sie können gezielt zu einem Element einer LazyColumn scrollen.
 */
