package de.rogallab.mobile.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import de.rogallab.mobile.MainApplication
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

      val seedJob = (application as MainApplication).seedJob

      setContent {
         AppTheme {
            // Nach einer Drehung ist der Job meist schon fertig.
            // Dann zeigt bereits der erste Frame die Navigation.
            var isSeeded by remember { mutableStateOf(seedJob.isCompleted) }

            // join() wartet nur auf den Job. Eine Drehung bricht das
            // Warten ab, aber nicht das Seeding im appScope.
            LaunchedEffect(seedJob) {
               seedJob.join()
               isSeeded = true
            }

            if (isSeeded) {
               AppNavigation()
            } else {
               Box(
                  modifier = Modifier.fillMaxSize(),
                  contentAlignment = Alignment.Center,
               ) {
                  CircularProgressIndicator()
               }
            }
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
 * Sie zeigt die Navigation erst nach dem Seeding. So lädt die Liste
 * beim ersten Start bereits die Beispieldaten.
 */
