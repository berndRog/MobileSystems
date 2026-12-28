package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.list.PeopleUiState

// PeopleScreen zeigt die Liste. Er kennt weder ViewModel noch Room.
@Composable
fun PeopleScreen(
   state: PeopleUiState,
   onUpdate: (String) -> Unit,
   onRemove: (String) -> Unit,
   modifier: Modifier = Modifier,
) {
   val tag = "<-PeopleScreen"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Laden: Room hat die erste Liste noch nicht geliefert.
   if (state.isLoading) {
      Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
         CircularProgressIndicator(modifier = Modifier.size(64.dp))
      }
   }

   // Daten da: Die Liste zeigt alle Personen, auch eine leere Liste.
   else {
      // LazyColumn erzeugt nur die Karten, die gerade sichtbar sind.
      LazyColumn(
         modifier = modifier.padding(horizontal = 16.dp),
         verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
         items(
            items = state.people,
            // Der Schlüssel bindet jede Karte an ihre Person. Nach dem Löschen
            // behält jede andere Karte ihren Zustand.
            key = { person: Person -> person.id },
         ) { person ->
            PersonCard(
               firstName = person.firstName,
               lastName = person.lastName,
               onUpdate = { onUpdate(person.id) },
               onRemove = { onRemove(person.id) },
            )
         }
      }
   }
}

/*
 * Didaktik
 * Eine Column erzeugt alle Kinder auf einmal. Eine LazyColumn erzeugt nur die
 * sichtbaren Elemente. Beim Scrollen kommen neue hinzu, alte fallen weg. So
 * bleibt auch eine lange Liste schnell.
 *
 * Der Screen zeigt, was der UiState sagt. Solange isLoading true ist,
 * erscheint eine Fortschrittsanzeige. Danach zeigt er die Liste, auch wenn
 * sie leer ist.
 *
 * items legt für jede Person eine Karte an. Der key ordnet die Karte der ID
 * zu, nicht ihrer Position. Löscht man eine Person, verschieben sich die
 * anderen Karten, ohne ihren Zustand zu tauschen.
 *
 * Lernziele
 * - Sie können eine Liste mit LazyColumn und items anzeigen.
 * - Sie können erklären, wozu ein stabiler key dient.
 */
