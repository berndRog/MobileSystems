package de.rogallab.mobile

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.BaseActivity
import de.rogallab.mobile.ui.people.create_detail.PersonAdapterSth
import de.rogallab.mobile.ui.people.create_detail.mvvm.comp.PersonAdapterMvvm
import de.rogallab.mobile.ui.theme.AppTheme

class MainActivity : BaseActivity(TAG) {

   override fun onCreate(savedInstanceState: Bundle?) {
      super.onCreate(savedInstanceState)

      // isComp = false blendet die Zähler der Recomposition aus.
      Alog.set(
         useAndroidLog = true,
         isVerbose = true,
         isDebug = true,
         isInfo = true,
         isComp = false
      )

      // Inhalte dürfen hinter den Systemleisten liegen. Der Scaffold hält
      // über innerPadding den nötigen Abstand.
      enableEdgeToEdge()

      setContent {
         Alog.d("<-ComposeView", "Composition")

         AppTheme {
            Scaffold(
               modifier = Modifier.fillMaxSize()
            ) { innerPadding ->

               // Drei Varianten desselben Formulars. Kommentieren Sie genau
               // eine ein: lokaler Zustand, MVVM oder MVI.
               PersonAdapterSth(
                  modifier = Modifier
                     .padding(innerPadding)
                     .fillMaxWidth().padding(horizontal = 8.dp)
               )

//               PersonAdapterMvvm(
//                  modifier = Modifier
//                     .padding(innerPadding).fillMaxWidth()
//               )

//               PersonAdapterMvi(
//                  modifier = Modifier
//                     .padding(innerPadding).fillMaxWidth()
//               )
            }
         }
      }
   }

   companion object {
      private const val TAG = "<-MainActivity"
   }
}