package de.rogallab.mobile

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.count.composables.CountAdapter
import de.rogallab.mobile.ui.count.composables.CountScreen1
import de.rogallab.mobile.ui.count.composables.CountScreen2
import de.rogallab.mobile.ui.count.composables.Stateholder
import de.rogallab.mobile.ui.theme.AppTheme

class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      // Alog schreibt in Logcat. isComp zeigt die Zähler der Recomposition.
      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = true
      )

      // Inhalte dürfen hinter den Systemleisten liegen. Der Scaffold hält
      // über innerPadding den nötigen Abstand.
      enableEdgeToEdge()

      // setContent legt fest, welches Composable die Activity zeigt.
      setContent {
         Alog.d(TAG,"setContent() Composition")

         // AppTheme legt Farben und Textstile für alle Composables fest.
         AppTheme {

            // Der Scaffold bietet Plätze für Leisten und Buttons. Hier
            // liefert er nur innerPadding.
            Scaffold(
               modifier = Modifier.fillMaxSize()
            ) { innerPadding ->

                  Alog.d(TAG, "before CountScreen() Composition")
                  // Vier Varianten desselben Zählers. Kommentieren Sie
                  // genau eine ein. CountScreen1 und CountScreen2 halten
                  // den Zustand selbst. Stateholder hebt ihn an.
                  // CountAdapter holt ihn aus dem ViewModel.
//                  CountScreen1(
//                     initCount = 0,
//                     modifier = Modifier
//                        .padding(innerPadding)
//                        .consumeWindowInsets(innerPadding)
//                        .padding(horizontal = 8.dp)
//                        .fillMaxWidth()
//                  )

//                  CountScreen2(
//                     initCount = 0,
//                     modifier = Modifier
//                        .padding(innerPadding)
//                        .consumeWindowInsets(innerPadding)
//                        .padding(horizontal = 8.dp)
//                        .fillMaxWidth()
//                  )

                  Stateholder(
                     initCount = 0,
                     modifier = Modifier
                        .padding(innerPadding)
                        // consumeWindowInsets verhindert, dass der Inhalt
                        // die Insets ein zweites Mal einrechnet.
                        .consumeWindowInsets(innerPadding)
                        .padding(horizontal = 8.dp)
                        .fillMaxWidth()
                  )

//                  CountAdapter(
//                     modifier = Modifier
//                        .padding(innerPadding)  // StateFlow
//                        .fillMaxWidth()
//                  )
            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}

// Die Vorschau zeigt CountScreen1 in Android Studio, ohne die App zu starten.
@Preview(showBackground = true)
@Composable
fun CountScreen1Preview() {
   AppTheme(darkTheme = false, dynamicColor = true) {
      Scaffold(
         modifier = Modifier.fillMaxSize()
      ) { innerPadding ->
         CountScreen1(
            initCount = 0,
            modifier = Modifier
               .padding(innerPadding)
               .consumeWindowInsets(innerPadding)
               .padding(horizontal = 8.dp)
               .fillMaxWidth()
         )
      }
   }
}

// Dieselbe Vorschau im dunklen Modus
@Preview(showBackground = true)
@Composable
fun CountScreen1DarkPreview() {
   AppTheme(darkTheme = true, dynamicColor = true) {
      Scaffold(
         modifier = Modifier.fillMaxSize()
      ) { innerPadding ->
         CountScreen1(
            initCount = 0,
            modifier = Modifier
               .padding(innerPadding)
               .consumeWindowInsets(innerPadding)
               .padding(horizontal = 8.dp)
               .fillMaxWidth()
         )
      }
   }
}

/*
 * Didaktik
 * Die Activity ist der Einstieg in die Oberfläche. Statt eines XML-Layouts
 * ruft sie setContent auf. Ab dann beschreibt Compose die Oberfläche mit
 * Funktionen.
 *
 * Ein Composable beschreibt, was zu sehen ist. Ändert sich ein State, den es
 * liest, führt Compose es erneut aus. Das heißt Recomposition. Die Zähler im
 * Log zeigen, wann das passiert.
 *
 * Die vier Varianten zeigen denselben Zähler. Sie unterscheiden sich nur darin,
 * wo der Zustand liegt. Vergleichen Sie im Log, was nach einer Drehung des
 * Geräts vom Zählerstand übrig bleibt.
 *
 * Lernziele
 * - Sie können ein Composable mit setContent in einer Activity anzeigen.
 * - Sie können eine Variante gezielt ein- und auskommentieren und ihr
 *   Verhalten im Log verfolgen.
 */
