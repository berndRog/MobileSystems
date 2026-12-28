package de.rogallab.mobile.ui.cars.create_update

import android.content.Context
import de.rogallab.mobile.R

class CarValidator(
   private val _context: Context,
) {
   fun validateManufacturer(value: String): String? =
      if (value.isBlank()) _context.getString(R.string.error_car_manufacturer_required)
      else null

   fun validateModel(value: String): String? =
      if (value.isBlank()) _context.getString(R.string.error_car_model_required)
      else null

   fun validatePrice(value: String): String? {
      if (value.isBlank()) return null
      val price = value.toIntOrNull()
      return if (price == null || price < 0) {
         _context.getString(R.string.error_car_price)
      }
      else null
   }

   // Save prüft das ganze Formular. Der erste Fehler beendet die Prüfung.
   // null heißt: Das Formular ist gültig.
   fun validateCar(form: CarForm): String? =
      validateManufacturer(form.manufacturer)
         ?: validateModel(form.model)
         ?: validatePrice(form.priceInput)
         ?: if (form.personId == null) {
            _context.getString(R.string.error_car_seller_required)
         }
         else if (form.imagePaths.isEmpty()) {
            _context.getString(R.string.error_car_image_required)
         }
         else null
}
