package de.rogallab.mobile

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.layout.ExampleBackgroundImage
import de.rogallab.mobile.ui.layout.ExampleBox
import de.rogallab.mobile.ui.layout.ExampleColumn
import de.rogallab.mobile.ui.layout.ExampleImage
import de.rogallab.mobile.ui.layout.ExampleRow
import de.rogallab.mobile.ui.theme.AppTheme

class MainActivity : BaseActivity(TAG) {
   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      Alog.set(useAndroidLog = true,
         isVerbose = true, isDebug = true, isInfo = true, isComp = true)

      enableEdgeToEdge()

      // setContent legt fest, welches Composable die Activity zeigt.
      setContent {

         // AppTheme legt Farben und Textstile für alle Composables fest.
         AppTheme {

            // Scaffold bietet Plätze für Leisten und Buttons.
            Scaffold { innerPadding ->

//               Text(
//                  text = "Hallo",
//                  modifier = Modifier
//                     .padding(innerPadding)  // Platz für Systemleiste oben und unten
//                     .padding(horizontal = 16.dp)          // Außenabstand links und rechts
//                     .fillMaxWidth()                       // volle (restliche) Breite
//                     .border(border = BorderStroke(1.dp, Color.Red))
//                     //.padding(16.dp)                  // Innenabstand Textumrandung
//                     .background(Color.Yellow)             // gelber Hintergrund
//                     .border(border = BorderStroke(1.dp, Color.Gray))
//               )

               val modifier = Modifier
                  .padding(innerPadding)                    // Platz für Systemleiste oben und unten
                  .padding(horizontal = 16.dp)             // Außenabstand links und rechts

               if (EXAMPLE == 1)
                  ExampleColumn(modifier = modifier)
               else if (EXAMPLE == 2)
                  ExampleRow(modifier = modifier)
               else if (EXAMPLE == 3)
                  ExampleBox(modifier = modifier)
               else if (EXAMPLE == 4)
                  ExampleImage(modifier = modifier)
               else if (EXAMPLE == 5)
                  ExampleBackgroundImage()
            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
      // EXAMPLE wählt das Beispiel: 1 Column, 2 Row, 3 Box, 4 Image,
      // 5 Hintergrundbild.
      private const val EXAMPLE = 5
   }
}
