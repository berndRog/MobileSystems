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

// verbindet ViewModel, Picker und Screen
@Composable
fun VideoViewerAdapter(
   viewModel: VideoViewerViewModel,
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
   onNavigateBack: () -> Unit,
   modifier: Modifier = Modifier,
) {
   val state by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Zurück schließt erst das Video; ohne Video verlässt die Navigation den Screen
   BackHandler(enabled = isActiveDestination && state.videoUri != null) {
      viewModel.onIntent(VideoViewerIntent.ClearVideo)
   }

   Scaffold(
      modifier = modifier,
      // nur aktiver Visit zeigt den Host: Meldung sonst doppelt
      snackbarHost = {
         if (isActiveDestination) {
            SnackbarHost(snackbarHostState)
         }
      },
   ) { innerPadding ->
      val contentModifier = Modifier
         .fillMaxSize()
         .padding(innerPadding)
         .consumeWindowInsets(innerPadding) // Insets nicht doppelt rechnen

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
 * Der Adapter verbindet VideoViewerViewModel, Picker und Screen. Er sammelt
 * den UiState und macht aus den Callbacks des Screens Intents.
 *
 * Der Viewer hat zwei Zustände in einem Screen. Der BackHandler sorgt für
 * die erwartete Reihenfolge: erst das Video schließen, dann den Screen.
 *
 * Der Picker aus Shared liegt im Adapter. Sein Launcher bleibt deshalb
 * registriert, wenn der Screen zwischen Auswahl und Player wechselt.
 *
 * Lernziele
 * - Sie können System Back innerhalb eines Screens mit BackHandler steuern.
 */
