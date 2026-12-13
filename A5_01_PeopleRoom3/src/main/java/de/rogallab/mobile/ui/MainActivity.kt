package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme

/**
 * Hostet die Compose-Anwendung. Fachlicher State und Persistenz gehören in ViewModels.
 * BaseActivity supplies shared Activity behavior; AppNavigation owns destinations.
 */
class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      // Inhalt hinter Systemleisten erlauben; Compose-Scaffolds berücksichtigen deren Insets.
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
 * Didaktik und Lernziele
 *
 * Die Activity stellt Theme und Navigation als Compose-Einstieg bereit.
 * Sie lädt keine Personen und verwaltet keine Formular- oder Bildsession.
 */
