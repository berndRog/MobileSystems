package de.rogallab.mobile.ui.videoviewer.comp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.ui.images.VideoPickerHandlerSingle
import de.rogallab.mobile.shared.ui.images.VideoPlayer
import de.rogallab.mobile.ui.videoviewer.VideoViewerIntent
import de.rogallab.mobile.ui.videoviewer.VideoViewerViewModel

// Stateful: Verbindet das ViewModel mit Picker und stateless Player.
//
// Zwei Zustände:
//   videoUri == null  -> selection: "Select video" / "Back to camera"
//   videoUri != null  -> Player: "Close" kehrt zum Auswahl-State zurück.
@Composable
fun VideoViewerAdapter(
   viewModel: VideoViewerViewModel,
   onNavigateBack: () -> Unit,
   modifier: Modifier = Modifier,
) {
   val uiState by viewModel.stateFlow.collectAsStateWithLifecycle()
   val videoUri = uiState.videoUri

   // Während ein Video angezeigt wird, kehrt Back zuerst zur Auswahl zurück.
   // Ohne Video ist der Handler deaktiviert und NavDisplay.onBack verlässt den Screen.
   BackHandler(enabled = videoUri != null) {
      viewModel.onIntent(VideoViewerIntent.ClearVideo)
   }

   VideoPickerHandlerSingle(
      onVideoSelected = { viewModel.onIntent(VideoViewerIntent.VideoSelected(it)) },
   ) { pickerActions ->

      if (videoUri == null) {
         // Auswahl-State: Video wählen oder zur Kamera zurückkehren.
         Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
         ) {
            Button(onClick = pickerActions.selectVideo) {
               Text(stringResource(R.string.action_select_video))
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
               onClick = onNavigateBack
            ) {
               Text(stringResource(R.string.action_back_to_camera))
            }
         }
      } else {
         // Player-State: Beim Verlassen der Komposition wird ExoPlayer freigegeben (onDispose).
         VideoPlayer(
            uri = videoUri,
            onSelectOther = pickerActions.selectVideo,
            // Das Schließen des Players kehrt zur Auswahl zurück, nicht zur Kamera.
            onClose = { viewModel.onIntent(VideoViewerIntent.ClearVideo) },
            modifier = modifier,
         )
      }
   }
}