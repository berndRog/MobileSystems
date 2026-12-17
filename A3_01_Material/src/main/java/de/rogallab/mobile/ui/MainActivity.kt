package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.create_detail.comp.PersonAdapter
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.people.list.comp.PeopleAdapter
import de.rogallab.mobile.ui.theme.AppTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      enableEdgeToEdge()

      setContent {

         // DetailScreen
         val personViewModel = koinViewModel<PersonViewModel> {
            parametersOf(null) // New Person
         // parametersOf("01000000-0000-0000-0000-000000000000")
         }

         // ListScreen
         val peopleViewModel = koinViewModel<PeopleViewModel>()

         AppTheme {

            PersonAdapter(
               viewModel = personViewModel
            )

//            PeopleAdapter(
//               viewModel = peopleViewModel
//            )

         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}
