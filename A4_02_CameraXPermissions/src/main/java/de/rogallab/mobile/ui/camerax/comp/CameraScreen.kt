package de.rogallab.mobile.ui.camerax.comp

import androidx.camera.core.SurfaceRequest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.rogallab.mobile.R
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.clip

// Zeigt nur den Zustand und meldet Aktionen.
@Composable
fun CameraScreen(
   surfaceRequest: SurfaceRequest?,
   isRecording: Boolean,
   audioGranted: Boolean,
   onTakePhoto: () -> Unit,
   onToggleRecording: () -> Unit,
   onOpenViewer: () -> Unit,
   modifier: Modifier = Modifier,
) {
   Box(modifier = modifier.fillMaxSize()) {

      // Der Sucher zeigt das Livebild.
      surfaceRequest?.let {
         CameraXViewfinder(
            surfaceRequest = it,
            modifier = Modifier.fillMaxSize(),
         )
      }

      if (isRecording) {
         Text(
            text = stringResource(R.string.camera_recording),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier
               .align(Alignment.TopStart)
               .clip(RoundedCornerShape(50))
               .background(Color.White.copy(alpha = 0.4f))
               .padding(16.dp),
         )
      }

      Column(
         modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(24.dp),
         horizontalAlignment = Alignment.CenterHorizontally,
         verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
         if (!audioGranted) {
            Text(
               text = stringResource(R.string.camera_no_audio_hint),
               style = MaterialTheme.typography.bodySmall,
               color = Color.White,
            )
         }
         Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
               .clip(RoundedCornerShape(50))
               .background(Color.Gray.copy(alpha = 0.4f))
               .padding(horizontal = 12.dp, vertical = 4.dp),
         ) {
            IconButton(
               onClick = onTakePhoto,
               enabled = !isRecording,
            ) {
               Icon(
                  imageVector = Icons.Filled.PhotoCamera,
                  contentDescription = stringResource(R.string.action_take_photo),
                  tint = Color.White,
                  modifier = Modifier.size(36.dp),
               )
            }
            IconButton(onClick = onToggleRecording) {
               Icon(
                  imageVector = if (isRecording) Icons.Filled.Stop
                     else Icons.Filled.FiberManualRecord,
                  contentDescription = stringResource(
                     if (isRecording) R.string.action_stop_video else R.string.action_start_video,
                  ),
                  tint = if (isRecording) MaterialTheme.colorScheme.error else Color.White,
                  modifier = Modifier.size(36.dp),
               )
            }

            IconButton(
               onClick = onOpenViewer,
               enabled = !isRecording,
            ) {
               Icon(
                  imageVector = Icons.Filled.PlayCircle,
                  contentDescription = stringResource(R.string.action_open_videos),
                  tint = Color.White,
                  modifier = Modifier.size(36.dp),
               )
            }
         }
      }
   }
}

/*
 * Didaktik
 * Der Screen kennt kein ViewModel. Er erhält den SurfaceRequest, den Zustand
 * der Aufnahme und Callbacks. CameraXViewfinder zeichnet das Livebild der
 * Preview. Die Knöpfe liegen in einer Box über dem Sucher.
 *
 * Während einer Aufnahme sind Foto und Viewer gesperrt. Der mittlere Knopf
 * wechselt zwischen Start und Stopp.
 *
 * Lernziele
 * - Sie können das Livebild von CameraX mit CameraXViewfinder anzeigen.
 * - Sie können einen Screen nur aus Werten und Callbacks aufbauen.
 */
