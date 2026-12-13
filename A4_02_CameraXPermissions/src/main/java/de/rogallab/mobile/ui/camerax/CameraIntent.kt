package de.rogallab.mobile.ui.camerax

// Ereignisse von der UI zum ViewModel als Benutzeraktionen
sealed interface CameraIntent {
   data object TakePhoto : CameraIntent
   data class ToggleRecording(val audioGranted: Boolean) : CameraIntent
}