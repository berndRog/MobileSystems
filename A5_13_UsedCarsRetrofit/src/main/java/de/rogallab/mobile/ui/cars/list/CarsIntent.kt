package de.rogallab.mobile.ui.cars.list

sealed interface CarsIntent {
   data object Create : CarsIntent
   data class Update(val carId: String) : CarsIntent

   // RequestRemove fragt nur nach. Erst ConfirmRemove löscht das Auto.
   data class RequestRemove(val carId: String) : CarsIntent

   data class ConfirmRemove(val carId: String) : CarsIntent
   data object RetryLoad : CarsIntent
   data object Read : CarsIntent
}
