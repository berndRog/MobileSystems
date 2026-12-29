package de.rogallab.mobile.ui.tdrives.create_update

sealed interface TDriveIntent {
   data class PersonChange(val personId: String?) : TDriveIntent
   data class CarChange(val carId: String?) : TDriveIntent
   data class StartChange(val start: String) : TDriveIntent
   data class CompletedChange(val isCompleted: Boolean) : TDriveIntent
   data object Save : TDriveIntent
   data object Cancel : TDriveIntent
   data object RetryLoad : TDriveIntent
   data object RetryPeople : TDriveIntent
   data object RetryCars : TDriveIntent
}
