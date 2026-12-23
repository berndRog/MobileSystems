package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.people.list.comp.TestLazyColumn
import de.rogallab.mobile.ui.theme.AppTheme
import org.koin.androidx.compose.koinViewModel

class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      enableEdgeToEdge()

      setContent {
         // koinViewModel bindet das ViewModel an die Activity. Nach einer
         // Drehung erhält die neue Activity dasselbe ViewModel.
         val personViewModel = koinViewModel<PersonViewModel>()
         val peopleViewModel = koinViewModel<PeopleViewModel>()

         AppTheme {
//            verschoben in die Adapter
//            Scaffold(
//               modifier = Modifier.fillMaxSize()
//            ) { innerPadding ->

            if (VERSION == 1)
               TestLazyColumn()
            else if (VERSION == 2)
               PersonAdapter(viewModel = personViewModel)
            else if (VERSION == 3)
               PeopleAdapter(viewModel = peopleViewModel)
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"

      private const val VERSION = 3
   }
}
