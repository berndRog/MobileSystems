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

      // Log-Settings
      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = true
      )

      // Enable edge-to-edge mode (status bar and navigation bar are transparent)
      enableEdgeToEdge()

      // Set the content of the activity to a composable function
      setContent {
         // Apply the app's theme
         AppTheme {
            val modifier = Modifier.safeDrawingPadding().padding(horizontal = 8.dp)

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
