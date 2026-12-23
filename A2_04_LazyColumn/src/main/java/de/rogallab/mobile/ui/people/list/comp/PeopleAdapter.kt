package de.rogallab.mobile.ui.people.list.comp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.list.PeopleIntent
import de.rogallab.mobile.ui.people.list.PeopleUiState
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.compose.viewmodel.koinActivityViewModel

// Der Adapter verbindet PeopleViewModel und PeopleScreen.
@Composable
fun PeopleAdapter(
   viewModel: PeopleViewModel = koinActivityViewModel<PeopleViewModel>(),
   modifier: Modifier = Modifier
) {
   val tag = "<-PeopleAdapter"
   // Der Zähler zeigt, wann Compose diesen Inhalt erneut ausführt.
   val nComp = remember { mutableIntStateOf(1) }
   SideEffect { Alog.c(tag, "Composition #${nComp.intValue++}") }

   // Der Adapter sammelt den UiState nur, solange die App sichtbar ist. Das
   // ViewModel beobachtet Room unabhängig davon.
   val state: PeopleUiState
      by viewModel.stateFlow.collectAsStateWithLifecycle()


   Scaffold(
      modifier = Modifier.fillMaxSize()
   ) { innerPadding ->

      val modifier = Modifier
         .padding(innerPadding)
         .padding(horizontal = 16.dp)
         .fillMaxSize()

      // Während des Ladens zeigt der Adapter noch nichts an.
      if (state.isLoading) {
         SideEffect { Alog.d(tag, "Loading ...") }
      }

      else {
         val people = state.people
         Alog.d(tag, "observed: ${state.people.size} people")

         PeopleScreen(
            people = people,
            onDetail = { person ->
               Alog.d(tag, "Details clicked: ${person.fullName}")
               viewModel.onIntent(PeopleIntent.OpenDetail(person))
            },
            onRemove = { person ->
               Alog.d(tag, "Delete clicked: ${person.fullName}")
               viewModel.onIntent(PeopleIntent.Remove(person))
            },
            modifier = modifier
         )
      }
   }
}