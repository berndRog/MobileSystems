package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.domain.entities.Person

// Ein Spielplatz für LazyColumn mit festen Beispieldaten.
@Composable
fun TestLazyColumn() {

   // mutableStateListOf meldet Änderungen der Liste an Compose.
   val people = remember {
      mutableStateListOf(
         Person("Arne", "Arndt"),
         Person("Berta", "Bauer"),
         Person("Cord", "Conrad"),
         Person("Dagmar", "Diehl")
      )
   }

   // Der Scaffold liefert über innerPadding den Abstand zu den Systemleisten.
   Scaffold { innerPadding ->

      LazyColumn(
         state = rememberLazyListState(),
         modifier = Modifier
            .padding(paddingValues = innerPadding)
            .padding(horizontal = 16.dp)
            .fillMaxSize()
      ) {
         // item fügt genau ein Element hinzu.
         item {
            HorizontalDivider()
            Text(
               text = "Single Item",
               modifier = Modifier
                  .padding(vertical = 8.dp)
                  .fillMaxWidth()
            )
            HorizontalDivider()
         }

         // items mit count kennt nur die Position. Nach dem Einfügen oder
         // Löschen gehört eine Position zu einer anderen Person.
         items(
            count = people.size,
         ) { index ->
            val person = people[index]
            Column(modifier = Modifier.fillMaxWidth()) {
               Text(
                  text = "$index",
                  modifier = Modifier.padding(top = 8.dp)
               )
               Text(
                  text = "${person.firstName} ${person.lastName}",
                  modifier = Modifier.padding(bottom = 8.dp))
               HorizontalDivider()
            }

         }

         // items mit key bindet jedes Element an seine Person.
         items(
            items = people,
            key = { person -> person.id }
         ) { person ->
            Column(modifier = Modifier.fillMaxWidth()) {
               Text(
                  text = person.id,
                  modifier = Modifier.padding(top = 8.dp)
               )
               Text(
                  text = "${person.firstName} ${person.lastName}",
                  modifier = Modifier.padding(bottom = 8.dp))
               HorizontalDivider()
            }
         }
      }
   }
}
