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

// Verbindet das ViewModel mit dem Picker und dem Player aus Shared.
// Ohne Video zeigt der Screen die Auswahl, mit Video den Player.
@Composable
fun VideoViewerAdapter(
   viewModel: VideoViewerViewModel,
   onNavigateBack: () -> Unit,
   modifier: Modifier = Modifier,
) {
   val uiState by viewModel.stateFlow.collectAsStateWithLifecycle()
   val videoUri = uiState.videoUri

   // Zurück schließt zuerst das Video. Ohne Video ist der Handler aus, und
   // die Navigation verlässt den Screen.
   BackHandler(enabled = videoUri != null) {
      viewModel.onIntent(VideoViewerIntent.ClearVideo)
   }

   VideoPickerHandlerSingle(
      onVideoSelected = { viewModel.onIntent(VideoViewerIntent.VideoSelected(it)) },
   ) { pickerActions ->

      if (videoUri == null) {
         // Auswahl: ein Video wählen oder zur Kamera zurück.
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
         // Verlässt der Player die Composition, gibt er den ExoPlayer frei.
         VideoPlayer(
            uri = videoUri,
            onSelectOther = pickerActions.selectVideo,
            // Schließen führt zur Auswahl, nicht zur Kamera.
            onClose = { viewModel.onIntent(VideoViewerIntent.ClearVideo) },
            modifier = modifier,
         )
      }
   }
}

/*
 * Didaktik
 * Der Viewer hat zwei Zustände in einem Screen. Der BackHandler sorgt für
 * die erwartete Reihenfolge: erst das Video schließen, dann den Screen.
 *
 * Picker und Player kommen aus Shared. Der Adapter verbindet sie nur mit dem
 * ViewModel.
 *
 * Lernziele
 * - Sie können System Back innerhalb eines Screens mit BackHandler steuern.
 */
