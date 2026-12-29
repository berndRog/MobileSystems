package de.rogallab.mobile.ui.tdrives.create_update

import android.content.Context
import de.rogallab.mobile.R
import de.rogallab.mobile.ui.common.DateTimeText

class TDriveValidator(
   private val _context: Context,
) {
   fun validateStart(value: String): String? =
      if (DateTimeText.parseOrNull(value) == null) {
         _context.getString(R.string.error_start)
      }
      else null

   // Save prüft das ganze Formular. Der erste Fehler beendet die Prüfung.
   // null heißt: Das Formular ist gültig.
   fun validateTDrive(form: TDriveForm): String? =
      if (form.personId == null) {
         _context.getString(R.string.error_driver_required)
      }
      else if (form.carId == null) {
         _context.getString(R.string.error_car_required)
      }
      else {
         validateStart(form.startInput)
      }
}
