package de.rogallab.mobile.shared.ui.images

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Stellt die Aktion zur Auswahl eines Videos bereit.
 * Eine ausgewählte Content-URI wird an den aktuellen Callback übergeben.
 * Schließen ohne Auswahl beendet den Vorgang ohne Ergebnis.
 */
@Composable
fun VideoPickerHandlerSingle(
   onVideoSelected: (Uri) -> Unit,
   content: @Composable (VideoPickerActions) -> Unit,
) {
   // Auch nach einer Recomposition steht dem Launcher der aktuelle
   // Callback zur Verfügung.
   val currentOnVideoSelected by rememberUpdatedState(onVideoSelected)
   val videoRequest = remember {
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
   }
   val launcher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
   ) { uri ->
      // Schließt der Benutzer die Auswahl ohne Video, bleibt der Callback aus.
      uri?.let { currentOnVideoSelected(it) }
   }
   content(
      VideoPickerActions(
         selectVideo = { launcher.launch(videoRequest) }
      )
   )
}