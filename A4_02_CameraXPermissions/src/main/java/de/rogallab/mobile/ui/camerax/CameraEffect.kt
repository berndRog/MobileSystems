package de.rogallab.mobile.ui.camerax

// Einmalige Ereignisse vom ViewModel zur UI; nur dafür werden Effects verwendet.
sealed interface CameraEffect {
   data class ShowMessage(val message: String) : CameraEffect
   data class ShowError(val message: String) : CameraEffect
}