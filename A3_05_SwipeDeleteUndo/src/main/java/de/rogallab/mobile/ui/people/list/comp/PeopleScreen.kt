package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.SwipeCard
import de.rogallab.mobile.shared.ui.lists.ScrollToItemIfNotVisible

@Composable
fun PeopleScreen(
   state: PeopleUiState,
   onRetry: () -> Unit,
   onDetail: (String) -> Unit,
   onDelete: (String) -> Unit,
   onRestoreHandled: () -> Unit,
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
         restoredPersonId = state.restoredPersonId,
         onRestoreHandled = onRestoreHandled,
         modifier = modifier.padding(horizontal = 16.dp),
      )
   }
}

@Composable
private fun PeopleList(
   people: List<Person>,
   onDetail: (String) -> Unit,
   onDelete: (String) -> Unit,
   restoredPersonId: String?,
   onRestoreHandled: () -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleScreen"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val listState = rememberLazyListState()
   ScrollToItemIfNotVisible(
      listState = listState,
      targetKey = restoredPersonId,
      items = people,
      keyOf = Person::id,
      onHandled = onRestoreHandled,
   )

   LazyColumn(
      state = listState,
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
         SwipeCard(
            onDetail = { onDetail(person.id) },
            onDelete = { onDelete(person.id) },
            detailContentDescription = stringResource(R.string.person_detail),
            deleteContentDescription = stringResource(R.string.action_delete),
            modifier = Modifier.animateItem(),
         ) {
            PersonCard(
               firstName = person.firstName,
               lastName = person.lastName,
               email = person.email,
               phone = person.phone,
               imagePath = person.imagePath
            )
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
 * Karte springt nach der Geste zurück. Der UiState blendet die Zeile während
 * Undo aus. animateItem zeigt diese Änderung als Bewegung.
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
