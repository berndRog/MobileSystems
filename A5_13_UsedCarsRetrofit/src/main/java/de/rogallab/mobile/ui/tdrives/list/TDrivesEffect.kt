package de.rogallab.mobile.ui.tdrives.list

sealed interface TDrivesEffect {

   data class ShowMessage(val message: String) : TDrivesEffect
   data class ShowError(val message: String) : TDrivesEffect

   // Dieser Effect fragt nur nach. Er löscht noch nichts.
   data class ConfirmRemove(
      val message: String,
      val actionLabel: String,
      val tDriveId: String,
   ) : TDrivesEffect

   // Ohne tDriveId öffnet sich ein leeres Formular.
   data class NavigateTo(val tDriveId: String? = null) : TDrivesEffect
}
