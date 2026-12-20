package de.rogallab.mobile

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.layout.ExampleBackgroundImage
import de.rogallab.mobile.ui.layout.ExampleImage
import de.rogallab.mobile.ui.layout.ExampleBox
import de.rogallab.mobile.ui.layout.ExampleColumn
import de.rogallab.mobile.ui.layout.ExampleFlowRow
import de.rogallab.mobile.ui.layout.ExampleRow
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

      // Inhalte dürfen hinter den Systemleisten liegen. safeDrawingPadding hält
      // den nötigen Abstand.
      enableEdgeToEdge()

      // setContent legt fest, welches Composable die Activity zeigt.
      setContent {
         // AppTheme legt Farben und Textstile für alle Composables fest.
         AppTheme {
            // Ohne Scaffold hält safeDrawingPadding den Inhalt frei von den
            // Systemleisten.
            val modifier = Modifier.safeDrawingPadding().padding(horizontal = 8.dp)

            // Kommentieren Sie genau ein Beispiel ein. ExampleColumn braucht
            // fillMaxHeight, damit weight die restliche Höhe verteilen kann.
            // ExampleBackgroundImage legt seine Abstände selbst fest.
            ExampleColumn(modifier = modifier.fillMaxHeight())
//            ExampleRow(modifier = modifier)
//            ExampleBox(modifier = modifier)
//            ExampleFlowRow(modifier = modifier)
//            ExampleImage(modifier = modifier)
//            ExampleBackgroundImage()
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}
