package de.rogallab.mobile.ui.videoviewer

import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class VideoViewerViewModel(
   initialVideoUri: String?,
) : ViewModel() {

   // Die URI aus dem Key ist der Startwert des Zustands.
   private val state = MutableStateFlow(
      VideoViewerUiState(videoUri = initialVideoUri?.toUri())
   )
   val stateFlow: StateFlow<VideoViewerUiState> = state.asStateFlow()

   init { Alog.v(TAG, "VideoViewerViewModel created, initialVideoUri = $initialVideoUri") }

   // Einziger Eingang für alle Aktionen aus der UI.
   fun onIntent(intent: VideoViewerIntent) {
      when (intent) {
         is VideoViewerIntent.VideoSelected ->
            state.update { it.copy(videoUri = intent.uri) }
         VideoViewerIntent.ClearVideo ->
            state.update { it.copy(videoUri = null) }
      }
   }

   companion object {
      private const val TAG = "<-VideoViewerVm"
   }
}
