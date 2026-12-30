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
   state: PeopleUiState,
   onRetry: () -> Unit,
   onUpdate: (String) -> Unit,
   onRemove: (String) -> Unit,
   // Der Screen meldet, dass er zur Person gescrollt hat. So scrollt er bei
   // der nächsten Neuzeichnung nicht noch einmal.
   onRestoreHandled: () -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleScreen"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val loadFailure = state.loadFailure
   // Laden: Room hat die erste Liste noch nicht geliefert. Eine leere Liste
   // wäre hier falsch. Sie sähe aus wie „keine Personen“.
   if (state.isLoading) {
      Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
         CircularProgressIndicator(modifier = Modifier.size(64.dp))
      }
   } else if (loadFailure != null) {
      // Ladefehler: Die Meldung ersetzt die Liste. Retry startet einen neuen
      // Ladeversuch. Der Fehler ist State und bleibt sichtbar, bis ein
      // Versuch gelingt. Eine Snackbar wäre bald weg, die Liste aber weiter
      // leer.
      Column(
         modifier = modifier.padding(24.dp),
         verticalArrangement = Arrangement.Center,
         horizontalAlignment = Alignment.CenterHorizontally,
      ) {
         Text(text = loadFailure)
         Button(onClick = { onRetry() }) {
            Text(text = stringResource(R.string.action_retry))
         }
      }
   }
   else {
      // Nach Undo liegt die Zeile vielleicht außerhalb des sichtbaren Bereichs.
      // Dann scrollt die Liste zu ihr.
      val listState = rememberLazyListState()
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
         // Der Abstand hält die letzte Zeile über dem FAB frei.
         contentPadding = PaddingValues(bottom = 96.dp),
         verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
         items(
            items = state.people,
            // Mit der ID erkennt Compose eine Zeile auch nach neuer Sortierung.
            key = { person: Person -> person.id },
         ) { person ->

            // Wischen nach rechts öffnet die Person. Wischen nach links blendet
            // sie aus.
            SwipeCard(
               onOpen = { onUpdate(person.id) },
               onRemove = { onRemove(person.id) },
               // Die Texte beschreiben die Icons, die beim Wischen erscheinen.
               // Sie kommen aus der App, weil Shared keine App-Texte kennt.
               openContentDescription = stringResource(R.string.person_update),
               deleteContentDescription = stringResource(R.string.action_delete),
               // Verschwindet eine Zeile, rücken die übrigen sichtbar nach.
               // Ohne animateItem springt die Liste.
               modifier = Modifier.animateItem(),
            ) {
               // PersonCard zeigt nur Daten. Die Gesten liegen in SwipeCard.
               // So lässt sich die Karte auch ohne Gesten verwenden.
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
