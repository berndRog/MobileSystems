package de.rogallab.mobile.ui.cars.create_update

sealed interface CarLoadFailure {
   val message: String

   data class NotFound(override val message: String) : CarLoadFailure
   data class Failed(override val message: String) : CarLoadFailure
}
