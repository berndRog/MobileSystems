package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.theme.AppTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

class MainActivity : BaseActivity(TAG) {

   // Activity-scoped ViewModels viewModelStoreOwner = MainActivity
   // ViewModel bei Bedarf hier in Activity / setContent initialisieren.
   // Verzögerte Initialisierung des ViewModel über Koin
   // private val _personViewModel: PersonViewModel by viewModel()

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      enableEdgeToEdge()

      setContent {
         // Create-/Detail-Screen
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(null) // Neue Person
            parametersOf("01000000-0000-0000-0000-000000000000")
         }

         // ListScreen
         val peopleViewModel = koinViewModel<PeopleViewModel>()

         AppTheme {
            Scaffold(
               modifier = Modifier.fillMaxSize()
            ) { innerPadding ->

//               PersonAdapter(
//                  viewModel = personViewModel,
//                  modifier = Modifier
//                     .padding(innerPadding)
//               )

               PeopleAdapter(
                  viewModel = peopleViewModel,
                  modifier = Modifier
                     .padding(innerPadding)
                     .padding(horizontal = 16.dp)
                     .fillMaxSize()
               )
            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}

@Composable
fun TestLazyColumn(
   modifier: Modifier = Modifier.Companion
) {

   val people = remember {
      mutableStateListOf(
         Person("Arne", "Arndt"),
         Person("Berta", "Bauer"),
         Person("Cord", "Conrad"),
         Person("Dagmar", "Diehl")
      )
   }

   LazyColumn(
      state = rememberLazyListState(),
      modifier = modifier
   ) {
      // Einzelnes Element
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

      // Mehrere Elemente über den Index adressieren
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

      // Mehrere Elemente mit Key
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

@Preview(showBackground = true)
@Composable
fun Preview() {

   val viewModel = koinViewModel<PersonViewModel>()

   AppTheme {
      Scaffold(
         contentWindowInsets = WindowInsets.safeDrawing,
         modifier = Modifier
            .padding(top = 8.dp)
            .padding(horizontal = 16.dp)
            .fillMaxSize()
      ) { innerPadding ->
//       LazyColumnTest()
//         TaskItem1(
//            id = 1,                            // State ↓
//            label = "Task",                      // State ↓
//            onClose = {},              // Event ↑  IconButton
//            onClicked = {}            // Event ↑  TaskItem
//         )

         // InputScreen zum Anlegen einer Person
         val viewModel = koinViewModel<PersonViewModel>()
         val personViewModel = org.koin.compose.viewmodel.koinViewModel<PersonViewModel> {
            parametersOf(null)
         }
         PersonAdapter(
            viewModel = personViewModel,
            modifier = Modifier
               .padding(innerPadding)
         )

//         PeopleAdapter(
//            modifier = Modifier
//               .padding(innerPadding)
//         )
      }
   }
}