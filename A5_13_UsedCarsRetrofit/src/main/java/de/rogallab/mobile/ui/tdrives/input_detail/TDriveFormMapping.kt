package de.rogallab.mobile.ui.tdrives.input_detail

import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.ui.common.DateTimeText
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

// Domain -> Formular: Start-Instant in lokalen Text für das TextField umwandeln.
fun TDrive.toTDriveForm(timeZone: TimeZone): TDriveForm = TDriveForm(
   id = id,
   personId = personId,
   carId = carId,
   startInput = DateTimeText.format(start.toLocalDateTime(timeZone)),
   isCompleted = isCompleted,
)

// Eingaben vor der Validierung normalisieren. Das Ergebnis bleibt ein TDriveForm,
// damit die UI die bereinigten Werte anzeigen kann.
fun TDriveForm.normalized(): TDriveForm = copy(
   startInput = startInput.trim(),
)

// Formular -> Domain: Erst nach erfolgreicher Validierung aufrufen.
// requireNotNull dokumentiert die durch den Validator gewährleistete Vorbedingung.
fun TDriveForm.toTDrive(timeZone: TimeZone): TDrive = TDrive(
   id = id,
   personId = requireNotNull(personId) { "A test drive requires a driver." },
   carId = requireNotNull(carId) { "A test drive requires a car." },
   start = DateTimeText.parse(startInput).toInstant(timeZone),
   isCompleted = isCompleted,
)
