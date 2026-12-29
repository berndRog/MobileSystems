package de.rogallab.mobile.ui.cars.create_update

import android.content.Context
import de.rogallab.mobile.R

class CarValidator(
   private val _context: Context,
) {
   fun validateManufacturer(value: String): String? =
      if (value.isBlank()) _context.getString(R.string.error_manufacturer_required)
      else null

   fun validateModel(value: String): String? =
      if (value.isBlank()) _context.getString(R.string.error_model_required)
      else null

   fun validatePrice(value: String): String? {
      if (value.isBlank()) return null
      val price = value.toIntOrNull()
      return if (price == null || price < 0) {
         _context.getString(R.string.error_price)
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
            _context.getString(R.string.error_seller_required)
         }
         else if (form.imagePaths.isEmpty()) {
            _context.getString(R.string.error_image_required)
         }
         else null
}

/*
 * Didaktik
 * Der Validator prüft, was das Formular allein entscheiden kann: Pflichtfelder,
 * das Format des Preises, Verkäufer und mindestens ein Bild. Ein leerer Preis
 * ist erlaubt. Das Auto hat dann noch keinen Preis.
 *
 * Ob der gewählte Verkäufer noch existiert, prüft der Validator nicht. Das
 * sichert der Fremdschlüssel in Room. Die Datenbank prüft auch dann, wenn eine
 * Prüfung in der App fehlt.
 *
 * Lernziele
 * - Sie können entscheiden, ob der Validator oder die Datenbank eine Regel
 *   prüft.
 */
