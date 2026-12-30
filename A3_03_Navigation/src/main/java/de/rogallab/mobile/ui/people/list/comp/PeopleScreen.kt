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
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.Alog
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
   // Daten da: Die Liste zeigt alle Personen, auch eine leere Liste.
   else {
      LazyColumn(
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

            // Die Karte meldet nur die ID. Der Screen kennt kein ViewModel.
            PersonCard(
               firstName = person.firstName,
               lastName = person.lastName,
               email = person.email,
               phone = person.phone,
               imagePath = person.imagePath,
               onUpdate = { onUpdate(person.id) },
               onRemove = { onRemove(person.id) },
            )
         }
      }
   }
}

/*
 * Didaktik
 * Ein Klick auf die Karte öffnet die Person. Der Löschbutton hat einen eigenen
 * Callback. Der Screen gibt beide Klicks nur weiter. Er kennt weder ViewModel
 * noch Navigation.
 *
 * LazyColumn erzeugt nur die sichtbaren Zeilen. Auch lange Listen bleiben
 * dadurch flüssig. Die ID dient als stabiler Key. Compose erkennt damit eine
 * Zeile wieder, wenn sich die Liste ändert.
 *
 * Lernziele
 * - Sie können Klicks auf eine Zeile über Callbacks weitergeben.
 * - Sie können begründen, wozu eine LazyColumn stabile Keys braucht.
 */
