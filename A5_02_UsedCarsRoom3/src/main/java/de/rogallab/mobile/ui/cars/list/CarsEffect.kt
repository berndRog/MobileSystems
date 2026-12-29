package de.rogallab.mobile.ui.cars.list

sealed interface CarsEffect {

   data class ShowMessage(val message: String) : CarsEffect
   data class ShowError(val message: String) : CarsEffect

   // Dieser Effect fragt nur nach. Er löscht noch nichts.
   data class ConfirmRemove(
      val message: String,
      val actionLabel: String,
      val carId: String,
   ) : CarsEffect

   // Ohne carId öffnet sich ein leeres Formular.
   data class NavigateTo(val carId: String? = null) : CarsEffect
}
