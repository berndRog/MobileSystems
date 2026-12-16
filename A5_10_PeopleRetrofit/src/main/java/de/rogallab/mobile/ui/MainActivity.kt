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
 * Didaktik
 * Die Activity startet Theme und Navigation. Zustand und Datenzugriffe liegen
 * in den ViewModels.
 *
 * Beim ersten Start füllt die App den leeren Server mit Beispieldaten. Die
 * Liste lädt nur einmal, sobald sie erscheint. Käme sie zu früh, bliebe sie
 * leer. Deshalb wartet die Activity auf das Ende des Seedings.
 *
 * Lernziele
 * - Sie können den Einstieg einer Compose-App vom Code der Features trennen.
 * - Sie können mit join auf einen laufenden Job warten.
 */
