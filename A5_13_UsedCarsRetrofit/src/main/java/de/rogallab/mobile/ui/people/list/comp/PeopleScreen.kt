package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.SwipeCard

@Composable
fun PeopleScreen(
   people: List<PersonListItem>,
   onDetail: (String) -> Unit,
   onDelete: (String) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleScreen"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val detailContentDescription = stringResource(R.string.person_detail)
   val deleteContentDescription = stringResource(R.string.action_delete)

   LazyColumn(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(8.dp),
   ) {
      // Mit der ID erkennt Compose eine Zeile auch nach neuer Sortierung.
      items(
         items = people,
         key = { person: PersonListItem -> person.id },
      ) { person ->

         SwipeCard(
            onDetail = { onDetail(person.id) },
            onDelete = { onDelete(person.id) },
            detailContentDescription = detailContentDescription,
            deleteContentDescription = deleteContentDescription,
            modifier = Modifier.animateItem(),
         ) {
            PersonCard(
               fullName = person.fullName,
               email = person.email,
               phone = person.phone,
               imagePath = person.imagePath,
               onDetail = { onDetail(person.id) },
            )
         }
      }
   }
}

/*
 * Didaktik
 * LazyColumn erzeugt nur die sichtbaren Zeilen. Auch lange Listen bleiben
 * dadurch flüssig. Die ID dient als stabiler Key. Compose erkennt damit eine
 * Zeile wieder, wenn sich die Sortierung ändert.
 *
 * SwipeCard meldet nur die Geste. Sie löscht nichts. Der Screen gibt die ID
 * der Person über einen Callback weiter. Die Zeile verschwindet erst, wenn
 * der Server eine neue Liste geliefert hat.
 *
 * Lernziele
 * - Sie können eine LazyColumn mit stabilen Keys aufbauen.
 * - Sie können eine Geste als Callback weitergeben.
 */
