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
import org.koin.androidx.compose.koinViewModel

// Stateful: Verbindet ViewModel, Lifecycle und Permissions mit dem stateless Screen.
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

   // Einmalige Effects getrennt vom persistenten UI-State behandeln.
   EffectHandler(viewModel.effects) { cameraEffect ->
      when (cameraEffect) {
         is CameraEffect.ShowMessage -> onMessage(cameraEffect.message)
         is CameraEffect.ShowError -> onError(cameraEffect.message)
      }
   }

   CameraAndAudioPermissionsHandler(modifier = modifier) { audioGranted ->

      // Nur bei erteilter CAMERA-Berechtigung komponiert.
      LaunchedEffect(lifecycleOwner) { viewModel.bindToCamera(lifecycleOwner) }

      CameraScreen(
         surfaceRequest = cameraUiState.surfaceRequest,
         isRecording = cameraUiState.isRecording,
         audioGranted = audioGranted,
         // Ereignisse werden als Intents an das ViewModel gesendet.
         onTakePhoto = { viewModel.onIntent(CameraIntent.TakePhoto) },
         onToggleRecording = {
            viewModel.onIntent(CameraIntent.ToggleRecording(audioGranted))
         },
         // Letzte Aufnahme, falls vorhanden; andernfalls öffnet der Viewer die Auswahl.
         onOpenViewer = {
            onOpenViewer(cameraUiState.lastVideoUri?.toString())
         },
      )
   }
}