package de.rogallab.mobile.ui.cars.list

sealed interface CarsIntent {
   // Der Adapter sendet Read, sobald die Liste aktiv wird.
   data object Read : CarsIntent
   data object RetryLoad : CarsIntent
   data object Create : CarsIntent
   data class Detail(val carId: String) : CarsIntent
   data class RequestRemove(val carId: String) : CarsIntent
   data class ConfirmRemove(val carId: String) : CarsIntent
}
