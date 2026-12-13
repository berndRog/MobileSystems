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
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.components.SwipeCard

/**
 * PersonListItem-Projektionen anzeigen und Zeilen-IDs über Callbacks zurückgeben.
 * Lade- und Fehlerzweige gehören zum Adapter; dieser Screen verwaltet keinen Beobachtungs-Job.
 */
@Composable
fun PeopleScreen(
   people: List<PersonListItem>,
   onDetail: (String) -> Unit,
   onDelete: (String) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleScreen"
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   val detailContentDescription = stringResource(R.string.person_detail)
   val deleteContentDescription = stringResource(R.string.action_delete)

   LazyColumn(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(8.dp),
   ) {
      items(
         items = people,
         // Elementidentität erhalten, wenn eine Namensänderung die Listensortierung verändert.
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
 * Didaktik und Lernziele
 *
 * - LazyColumn zeigt PersonListItem-Projektionen; stabile IDs erhalten die
 *   Identität der Zeilen bei Änderungen und neuer Sortierung.
 * - SwipeCard meldet Aktionen, entfernt aber keinen Datensatz.
 * - Der Adapter erzeugt daraus Intents. Das ViewModel fordert eine Bestätigung
 *   an, die der Host als Action-Snackbar darstellt.
 * - Nur deren Action sendet ConfirmRemove; ohne Bestätigung bleibt die Liste bestehen.
 */
