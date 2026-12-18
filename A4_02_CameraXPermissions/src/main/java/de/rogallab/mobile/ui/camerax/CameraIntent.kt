package de.rogallab.mobile.ui.camerax

// Aktionen des Nutzers, die die UI an das ViewModel sendet.
sealed interface CameraIntent {
   data object TakePhoto : CameraIntent
   data class ToggleRecording(val audioGranted: Boolean) : CameraIntent
}