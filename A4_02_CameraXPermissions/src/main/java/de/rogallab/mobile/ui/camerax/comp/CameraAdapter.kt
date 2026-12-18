package de.rogallab.mobile.ui.camerax.comp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.rogallab.mobile.shared.ui.effects.EffectHandler
import de.rogallab.mobile.ui.camerax.CameraAndAudioPermissionsHandler
import de.rogallab.mobile.ui.camerax.CameraEffect
import de.rogallab.mobile.ui.camerax.CameraIntent
import de.rogallab.mobile.ui.camerax.CameraViewModel

// Verbindet ViewModel, Lifecycle und Berechtigungen mit dem Screen.
@Composable
fun CameraAdapter(
   viewModel: CameraViewModel,
   onMessage: (String) -> Unit,
   onError: (String) -> Unit,
   onOpenViewer: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val lifecycleOwner = LocalLifecycleOwner.current
   val cameraUiState by viewModel.stateFlow.collectAsStateWithLifecycle()

   // Effects sind einmalig und getrennt vom UiState.
   EffectHandler(viewModel.effects) { cameraEffect ->
      when (cameraEffect) {
         is CameraEffect.ShowMessage -> onMessage(cameraEffect.message)
         is CameraEffect.ShowError -> onError(cameraEffect.message)
      }
   }

   CameraAndAudioPermissionsHandler(modifier = modifier) { audioGranted ->

      // Läuft nur mit Kamerarechten. Beim Verlassen bricht Compose den Effect
      // ab, und bindToCamera gibt die Kamera frei.
      LaunchedEffect(lifecycleOwner) { viewModel.bindToCamera(lifecycleOwner) }

      CameraScreen(
         surfaceRequest = cameraUiState.surfaceRequest,
         isRecording = cameraUiState.isRecording,
         audioGranted = audioGranted,
         // Aktionen gehen als Intents an das ViewModel.
         onTakePhoto = { viewModel.onIntent(CameraIntent.TakePhoto) },
         onToggleRecording = {
            viewModel.onIntent(CameraIntent.ToggleRecording(audioGranted))
         },
         // Letzte Aufnahme, sonst öffnet der Viewer die Auswahl.
         onOpenViewer = {
            onOpenViewer(cameraUiState.lastVideoUri?.toString())
         },
      )
   }
}
