package de.rogallab.mobile.ui.tdrives.create_update

sealed interface TDriveEffect {
   data class ShowError(val message: String) : TDriveEffect
   // Saved und Cancelled beenden den Visit. AppNavigation wählt dazu den
   // passenden PopReason.
   data object Saved : TDriveEffect
   data object Cancelled : TDriveEffect
}
