package de.rogallab.mobile.ui.tdrives.input_detail

import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.ui.common.DateTimeText
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

// Beim Mapping ins Formular wird der gespeicherte Zeitpunkt als lokaler
// Eingabetext formatiert.
fun TDrive.toTDriveForm(timeZone: TimeZone): TDriveForm = TDriveForm(
   id = id,
   personId = personId,
   carId = carId,
   startInput = DateTimeText.format(start.toLocalDateTime(timeZone)),
   isCompleted = isCompleted,
)

// Die Normalisierung erzeugt eine Kopie des Formulars vor der Prüfung.
// So kann die UI die bereinigten Eingabewerte anzeigen.
fun TDriveForm.normalized(): TDriveForm = copy(
   startInput = startInput.trim(),
)

// Der Aufrufer validiert die Eingaben vor dem Domain-Mapping.
// requireNotNull prüft die erwarteten Pflichtangaben für Fahrer und Fahrzeug.
fun TDriveForm.toTDrive(timeZone: TimeZone): TDrive = TDrive(
   id = id,
   personId = requireNotNull(personId) { "A test drive requires a driver." },
   carId = requireNotNull(carId) { "A test drive requires a car." },
   start = DateTimeText.parse(startInput).toInstant(timeZone),
   isCompleted = isCompleted,
)
