package de.rogallab.mobile.ui.camerax

// Einmalige Meldungen vom ViewModel an die UI.
sealed interface CameraEffect {
   data class ShowMessage(val message: String) : CameraEffect
   data class ShowError(val message: String) : CameraEffect
}