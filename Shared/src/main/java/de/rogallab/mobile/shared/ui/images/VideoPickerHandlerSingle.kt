package de.rogallab.mobile.shared.ui.images

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

// Wählt ein Video und leitet dessen Content-URI weiter.
@Composable
fun VideoPickerHandlerSingle(
   onVideoSelected: (Uri) -> Unit,
   content: @Composable (VideoPickerActions) -> Unit,
) {
   // Den neuesten Callback nach Recomposition verfügbar halten.
   val currentOnVideoSelected by rememberUpdatedState(onVideoSelected)
   val videoRequest = remember {
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
   }
   val launcher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
   ) { uri ->
      // Das Schließen des Pickers ohne Auswahl erzeugt kein Ereignis.
      uri?.let { currentOnVideoSelected(it) }
   }
   content(
      VideoPickerActions(
         selectVideo = { launcher.launch(videoRequest) }
      )
   )
}