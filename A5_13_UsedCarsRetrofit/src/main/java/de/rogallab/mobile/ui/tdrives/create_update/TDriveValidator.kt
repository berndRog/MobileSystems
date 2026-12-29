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

/*
 * Didaktik
 * Der Validator prüft nur das Formular: Fahrer, Auto und eine lesbare
 * Startzeit. Dafür braucht er keine Daten vom Server.
 *
 * Den Abstand zu anderen Probefahrten kann er nicht prüfen. Dazu muss jemand
 * die Probefahrten des Autos lesen. Das übernimmt der Server beim Speichern.
 * Die Regel steht damit dort, wo die nötigen Daten verfügbar sind.
 *
 * Lernziele
 * - Sie können eine Regel für das Formular von einer fachlichen Regel mit
 *   Zugriff auf Daten unterscheiden.
 */
