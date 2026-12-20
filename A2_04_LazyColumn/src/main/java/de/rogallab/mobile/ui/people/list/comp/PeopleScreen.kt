package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog

// PeopleScreen zeigt die Liste. Er kennt weder ViewModel noch Room.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(
   people: List<Person>,
   onDetail: (Person) -> Unit,
   onRemove: (Person) -> Unit,
   modifier: Modifier = Modifier
) {
   val tag = "<-PeopleScreen"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // LazyColumn erzeugt nur die Karten, die gerade sichtbar sind.
   LazyColumn(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(8.dp)
   ) {
      items(
         items = people,
         // Der Schlüssel bindet jede Karte an ihre Person. Nach dem Löschen
         // behält jede andere Karte ihren Zustand.
         key = { it: Person -> it.id }
      ) { person ->

         SideEffect { Alog.d(tag, "Person: ${person.fullName}") }

         PersonCard(
            firstName = person.firstName,
            lastName = person.lastName,
            onDetail = {
               Alog.d(tag, "onDetail clicked")
               onDetail(person)
            },
            onRemove = {
               Alog.d(tag, "onRemove clicked}")
               onRemove(person)
            }
         )
      }
   }
}

/*
 * Didaktik
 * Eine Column erzeugt alle Kinder auf einmal. Eine LazyColumn erzeugt nur die
 * sichtbaren Elemente. Beim Scrollen kommen neue hinzu, alte fallen weg. So
 * bleibt auch eine lange Liste schnell.
 *
 * items legt für jede Person eine Karte an. Der key ordnet die Karte der ID
 * zu, nicht ihrer Position. Löscht man eine Person, verschieben sich die
 * anderen Karten, ohne ihren Zustand zu tauschen.
 *
 * Lernziele
 * - Sie können eine Liste mit LazyColumn und items anzeigen.
 * - Sie können erklären, wozu ein stabiler key dient.
 */
