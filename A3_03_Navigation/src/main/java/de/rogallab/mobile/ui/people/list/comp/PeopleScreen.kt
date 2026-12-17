package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.shared.domain.utilities.Alog

@Composable
fun PeopleScreen(
   state: PeopleUiState,
   onRetry: () -> Unit,
   onDetail: (String) -> Unit,
   onDelete: (String) -> Unit,
   modifier: Modifier = Modifier,
) {
   val loadFailure = state.loadFailure
   if (state.isLoading) {
      Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
         CircularProgressIndicator(modifier = Modifier.size(64.dp))
      }
   } else if (loadFailure != null) {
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
   } else {
      PeopleList(
         people = state.people,
         onDetail = onDetail,
         onDelete = onDelete,
         modifier = modifier.padding(horizontal = 16.dp),
      )
   }
}

@Composable
private fun PeopleList(
   people: List<Person>,
   onDetail: (String) -> Unit,
   onDelete: (String) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleScreen"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   LazyColumn(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(8.dp),
   ) {
      items(
         items = people,
         // Mit der ID erkennt Compose eine Zeile auch nach neuer Sortierung.
         key = { person: Person -> person.id },
      ) { person ->

         // Wischen nach rechts öffnet die Person. Wischen nach links fragt vor
         // dem Löschen nach.
         PersonCard(
            firstName = person.firstName,
            lastName = person.lastName,
            email = person.email,
            phone = person.phone,
            imagePath = person.imagePath,
            onDetail = { onDetail(person.id) },
            onDelete = { onDelete(person.id) },
         )
      }
   }
}

/*
 * Didaktik
 * Ein Klick auf die Karte öffnet die Person. Der Löschbutton hat einen
 * eigenen Callback. Die Liste ändert sich, sobald Room neue Daten liefert.
 *
 * LazyColumn erzeugt nur die sichtbaren Zeilen. Auch lange Listen bleiben
 * dadurch flüssig. Die ID dient als stabiler Key. Compose erkennt damit eine
 * Zeile wieder, wenn sich die Liste ändert.
 *
 * Lernziele
 * - Sie können einen Klick auf eine Karte weitergeben.
 * - Sie können begründen, wozu eine LazyColumn stabile Keys braucht.
 */
