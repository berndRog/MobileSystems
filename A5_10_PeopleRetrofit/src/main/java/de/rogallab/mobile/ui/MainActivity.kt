package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.theme.AppTheme

/**
 * Stellt den Einstieg in die Compose-Anwendung bereit.
 * Feature-ViewModels verwalten Zustand und Datenzugriffe. BaseActivity stellt
 * das gemeinsame Activity-Verhalten bereit. AppNavigation bindet die Ziele ein.
 */
class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      // Edge-to-Edge erlaubt Inhalte hinter Systemleisten.
      // Die Scaffolds berücksichtigen deren Insets.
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
