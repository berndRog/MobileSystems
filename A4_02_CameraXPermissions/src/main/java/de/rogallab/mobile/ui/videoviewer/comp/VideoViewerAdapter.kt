package de.rogallab.mobile.ui.videoviewer.comp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.shared.ui.images.VideoPickerHandlerSingle
import de.rogallab.mobile.ui.videoviewer.VideoViewerIntent
import de.rogallab.mobile.ui.videoviewer.VideoViewerViewModel

// Verbindet das ViewModel mit dem Picker und dem Screen.
@Composable
fun VideoViewerAdapter(
   viewModel: VideoViewerViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onNavigateBack: () -> Unit,
   modifier: Modifier = Modifier,
) {
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Zurück schließt zuerst das Video. Ohne Video ist der Handler aus, und
   // die Navigation verlässt den Screen.
   BackHandler(enabled = isActiveDestination && state.videoUri != null) {
      viewModel.onIntent(VideoViewerIntent.ClearVideo)
   }

   Scaffold(
      modifier = modifier,
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState)
         }
      },
   ) { innerPadding ->
      val contentModifier = Modifier
         .fillMaxSize()
         .padding(innerPadding)
         .consumeWindowInsets(innerPadding)

      VideoPickerHandlerSingle(
         onVideoSelected = { viewModel.onIntent(VideoViewerIntent.VideoSelected(it)) },
      ) { pickerActions ->
         VideoViewerScreen(
            videoUri = state.videoUri,
            onSelectVideo = pickerActions.selectVideo,
            onCloseVideo = { viewModel.onIntent(VideoViewerIntent.ClearVideo) },
            onNavigateBack = onNavigateBack,
            modifier = contentModifier,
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
