package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme

class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      // Inhalte dürfen hinter den Systemleisten liegen. Die Scaffolds halten
      // über Insets den nötigen Abstand.
      enableEdgeToEdge()

      setContent {
         AppTheme {
            AppNavigation()
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}

/*
 * Didaktik
 * Die Activity startet Theme und Navigation. Zustand und Datenzugriffe liegen
 * in den ViewModels.
 *
 * Lernziele
 * - Sie können den Einstieg einer Compose-App vom Code der Features trennen.
 */
