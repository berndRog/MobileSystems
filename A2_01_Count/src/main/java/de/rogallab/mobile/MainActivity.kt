package de.rogallab.mobile

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
      Alog.set(useAndroidLog = true,
         isVerbose = true, isDebug = true, isInfo = true, isComp = true)

      // Inhalte dürfen hinter den Systemleisten liegen. Der Scaffold hält
      // über innerPadding den nötigen Abstand.
      enableEdgeToEdge()

      // setContent legt fest, welches Composable die Activity zeigt.
      setContent {
         Alog.d(TAG, "setContent() Composition")

         // AppTheme legt Farben und Textstile für alle Composables fest.
         AppTheme {

            // Scaffold bietet Plätze für Leisten und Buttons.
            // Hier liefert er nur innerPadding.
            Scaffold(
               modifier = Modifier.fillMaxSize()
            ) { innerPadding ->

               // 1: Stateful Composable, Zugriff über .value
               // val state: MutableState<Int> = remember { mutableIntStateOf(initCount) }
               if (VERSION == 1) {
                  CountScreen1(
                     initCount = 0,
                     modifier = Modifier
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                  )
               }

               // 2: Stateful Composable mit Delegation über by
               // var count: Int by remember { mutableIntStateOf(initCount) }
               else if(VERSION == 2) {
                  CountScreen2(
                     initCount = 0,
                     modifier = Modifier
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                  )
               }

               // 3: Stateless Composable, der Stateholder hält den Zustand
               else if(VERSION == 3) {
                  Stateholder(
                     initCount = 0,
                     modifier = Modifier
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                  )
               }

               // 4: Stateless Composable, das ViewModel hält den Zustand
               else if( VERSION == 4) {
                  CountAdapter(
                     modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxWidth()
                  )
               }
            } // Ende Scaffold
         } // Ende AppTheme
      } // Ende setContent
   }

   companion object {
      private const val TAG = "<-MainActivity"

      // VERSION wählt die Variante. Genau eine Zeile ist aktiv.
      private const val VERSION = 1     // CountScreen1, MutableState mit .value
      // private const val VERSION = 2  // CountScreen2, Delegation mit by
      // private const val VERSION = 3  // Stateholder + CountScreen3
      // private const val VERSION = 4  // CountAdapter + CountViewModel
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
 * - Sie können eine Variante über VERSION auswählen und ihr Verhalten im
 *   Log verfolgen.
 */
