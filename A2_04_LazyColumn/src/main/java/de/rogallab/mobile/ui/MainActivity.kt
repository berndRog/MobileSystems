package de.rogallab.mobile.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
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
            Scaffold(
               modifier = Modifier.fillMaxSize()
            ) { innerPadding ->

               val modifier = Modifier
                  .padding(innerPadding)
                  .padding(horizontal = 16.dp)
                  .fillMaxSize()

               if(VERSION == 1)
                  TestLazyColumn(modifier = modifier)
               else if(VERSION == 2)
                  PersonAdapter(viewModel = personViewModel, modifier = modifier)
               else if(VERSION == 3)
                  PeopleAdapter(viewModel = peopleViewModel, modifier = modifier)

            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"

      private const val VERSION = 3
   }
}
