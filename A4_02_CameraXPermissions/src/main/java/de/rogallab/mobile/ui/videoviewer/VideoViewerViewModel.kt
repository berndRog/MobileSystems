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

   private val _stateFlow = MutableStateFlow( // URI aus dem Key ist der Startwert
      VideoViewerUiState(videoUri = initialVideoUri?.toUri()),
   )
   val stateFlow: StateFlow<VideoViewerUiState> = _stateFlow.asStateFlow()

   init { Alog.v(TAG, "VideoViewerViewModel created, initialVideoUri = $initialVideoUri") }

   // einziger Eingang: Dispatcher für UI-Aktionen
   fun onIntent(intent: VideoViewerIntent) {
      when (intent) {
         is VideoViewerIntent.VideoSelected ->
            _stateFlow.update { it.copy(videoUri = intent.uri) }
         VideoViewerIntent.ClearVideo ->
            _stateFlow.update { it.copy(videoUri = null) }
      }
   }

   companion object {
      private const val TAG = "<-VideoViewerViewModel"
   }
}

/*
 * Didaktik
 * Das ViewModel hält nur die URI des Videos. Der Startwert kommt aus dem
 * VideoViewerKey. Jeder Visit erhält über Koin ein eigenes ViewModel.
 *
 * Es gibt kein Repository und keine Effects. VideoSelected und ClearVideo
 * ändern nur den UiState.
 *
 * Lernziele
 * - Sie können einem ViewModel über parametersOf einen Startwert übergeben.
 */
