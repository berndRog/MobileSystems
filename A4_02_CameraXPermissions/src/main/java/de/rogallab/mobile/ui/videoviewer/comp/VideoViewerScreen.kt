package de.rogallab.mobile.ui.videoviewer.comp

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.ui.images.VideoPlayer

// Zeigt ohne Video die Auswahl und mit Video den Player.
@Composable
fun VideoViewerScreen(
   videoUri: Uri?,
   onSelectVideo: () -> Unit,
   onCloseVideo: () -> Unit,
   onNavigateBack: () -> Unit,
   modifier: Modifier = Modifier,
) {
   if (videoUri == null) {
      Column(
         modifier = modifier.fillMaxSize(),
         verticalArrangement = Arrangement.Center,
         horizontalAlignment = Alignment.CenterHorizontally,
      ) {
         Button(onClick = onSelectVideo) {
            Text(stringResource(R.string.action_select_video))
         }
         Spacer(Modifier.height(12.dp))
         OutlinedButton(onClick = onNavigateBack) {
            Text(stringResource(R.string.action_back_to_camera))
         }
      }
   }
   else {
      // Verlässt der Player die Composition, gibt er den ExoPlayer frei.
      VideoPlayer(
         uri = videoUri,
         onSelectOther = onSelectVideo,
         // Schließen führt zur Auswahl, nicht zur Kamera.
         onClose = onCloseVideo,
         modifier = modifier,
      )
   }
}

/*
 * Didaktik
 * Der Screen leitet seine Anzeige nur aus videoUri ab. Ohne URI zeigt er die
 * Auswahl. Mit URI zeigt er den VideoPlayer aus Shared.
 *
 * Der Screen kennt weder ViewModel noch Picker. Er erhält die URI und
 * Callbacks vom Adapter. Das entspricht dem PeopleScreen in A3_04.
 *
 * Lernziele
 * - Sie können einen Screen mit zwei Zuständen aus einem Wert ableiten.
 */
