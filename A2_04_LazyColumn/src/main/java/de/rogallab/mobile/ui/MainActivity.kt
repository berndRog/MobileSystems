package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.theme.AppTheme
import org.koin.androidx.compose.koinViewModel
import de.rogallab.mobile.ui.people.list.comp.TestLazyColumn

class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      enableEdgeToEdge()

      setContent {
         // koinViewModel bindet das ViewModel an die Activity. Nach einer
         // Drehung erhält die neue Activity dasselbe ViewModel.
         val peopleViewModel = koinViewModel<PeopleViewModel>()

         AppTheme {
            Scaffold(
               modifier = Modifier.fillMaxSize()
            ) { innerPadding ->

               val modifier = Modifier
                  .padding(innerPadding)
                  .padding(horizontal = 16.dp)
                  .fillMaxSize()
               // TestLazyColumn zeigt drei Arten, Elemente anzulegen.
               // Kommentieren Sie dafür PeopleAdapter aus.
               PeopleAdapter(viewModel = peopleViewModel, modifier = modifier)
//               TestLazyColumn(modifier = modifier)
            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}
