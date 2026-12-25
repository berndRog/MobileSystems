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

      // Inhalte dürfen hinter den Systemleisten liegen. Die Scaffolds halten
      // über Insets den nötigen Abstand.
      enableEdgeToEdge()

      setContent {

         // Navigation gibt es hier noch nicht. DETAIL wählt den Screen. Im
         // Editor bestimmt parametersOf die Person, null legt eine neue an.
         AppTheme {

            if(DETAIL) {
               PersonAdapter(viewModel = koinViewModel<PersonViewModel> {
               // parametersOf(null)
                  parametersOf("01000000-0000-0000-0000-000000000000")
               })
            }
            else {
               PeopleAdapter(
                  viewModel = koinViewModel<PeopleViewModel>()
               )
            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
      // true = Editor (PersonAdapter), false = Liste (PeopleAdapter)
      private const val DETAIL = false
   }
}

/*
 * Didaktik
 * Die Activity ist der Einstieg in die Oberfläche. Sie holt die ViewModels aus
 * Koin und setzt das Theme. Danach zeigt sie genau einen Screen: den Editor
 * oder die Liste. Den Screen wählen Sie im Code aus.
 *
 * koinViewModel bindet ein ViewModel an die Activity. Nach einer Drehung des
 * Geräts ist die Activity neu, das ViewModel aber dasselbe. Eingaben bleiben
 * deshalb erhalten.
 *
 * Die ID der Person gelangt mit parametersOf in das ViewModel.
 *
 * Lernziele
 * - Sie können ein Composable mit Theme und ViewModel in einer Activity
 *   anzeigen.
 * - Sie können einem ViewModel über Koin einen Parameter übergeben.
 */
