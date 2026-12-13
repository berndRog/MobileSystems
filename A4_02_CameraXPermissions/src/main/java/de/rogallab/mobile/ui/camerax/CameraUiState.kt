package de.rogallab.mobile.ui.camerax

import android.net.Uri
import androidx.camera.core.SurfaceRequest

// Persistenter UI-State: alle zum Rendern des Screens benötigten Daten.
data class CameraUiState(
   val surfaceRequest: SurfaceRequest? = null,   // Bildquelle für den Viewfinder
   val isRecording: Boolean = false,
   val lastVideoUri: Uri? = null                 // Zuletzt veröffentlichtes Video, das der Viewer öffnet
)