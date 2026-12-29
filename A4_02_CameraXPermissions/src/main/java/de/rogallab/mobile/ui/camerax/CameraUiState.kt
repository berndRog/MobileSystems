package de.rogallab.mobile.ui.camerax

import android.net.Uri
import androidx.camera.core.SurfaceRequest

// Alles, was der Screen zum Zeichnen braucht.
data class CameraUiState(
   // Bildquelle des Suchers
   val surfaceRequest: SurfaceRequest? = null,
   val isRecording: Boolean = false,
   // zuletzt veröffentlichtes Video
   val lastVideoUri: Uri? = null,
)