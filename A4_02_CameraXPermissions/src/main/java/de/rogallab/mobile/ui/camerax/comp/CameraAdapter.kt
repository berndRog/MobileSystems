package de.rogallab.mobile.ui.camerax.comp

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
   snackbarHostState: SnackbarHostState,
   isActiveDestination: Boolean,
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

   Scaffold(
      modifier = modifier,
      // Nur der aktive Visit zeigt den Host. Während der Animation erscheint
      // eine Meldung so nicht doppelt.
      snackbarHost = {
         if (isActiveDestination) {
            // Die Snackbar lässt die Kamerabuttons für den Wechsel frei.
            SnackbarHost(
               hostState = snackbarHostState,
               modifier = Modifier.padding(bottom = 80.dp),
            )
         }
      },
   ) { innerPadding ->
      // consumeWindowInsets verhindert, dass der Inhalt die Insets ein zweites
      // Mal einrechnet.
      val contentModifier = Modifier
         .fillMaxSize()
         .padding(innerPadding)
         .consumeWindowInsets(innerPadding)

      CameraAndAudioPermissionsHandler(modifier = contentModifier) { audioGranted ->

         // Läuft nur mit Kamerarechten. Beim Verlassen bricht Compose den
         // Effect ab, und bindToCamera gibt die Kamera frei.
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
}

/*
 * Didaktik
 * Der Adapter verbindet CameraViewModel, Lifecycle und Berechtigungen mit dem
 * CameraScreen. Aus den Callbacks des Screens macht er Intents.
 *
 * bindToCamera ist keine Nutzeraktion und deshalb kein Intent. Der
 * LaunchedEffect startet die Bindung, sobald die Kamera erlaubt ist. Verlässt
 * der Visit die Composition, bricht der Effect ab. Die Kamera wird frei.
 *
 * Das Scaffold zeigt die Snackbar. Sie liegt über der Buttonleiste. So bleiben
 * die Knöpfe bedienbar, auch während eine Meldung sichtbar ist.
 *
 * Lernziele
 * - Sie können CameraX über einen LaunchedEffect an die Composition binden.
 * - Sie können UiState, Effects und Scaffold in einem Adapter verbinden.
 */
