package de.rogallab.mobile.ui.tdrives.list

sealed interface TDrivesIntent {
   data object Create : TDrivesIntent
   data class Update(val tDriveId: String) : TDrivesIntent

   // RequestRemove fragt nur nach. Erst ConfirmRemove löscht die
   // Probefahrt.
   data class RequestRemove(val tDriveId: String) : TDrivesIntent

   data class ConfirmRemove(val tDriveId: String) : TDrivesIntent
   data object RetryLoad : TDrivesIntent
   data object Read : TDrivesIntent
}
