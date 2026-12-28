package de.rogallab.mobile.ui.tdrives.create_update

import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.ui.common.DateTimeText
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

// Vorschlag für eine neue Probefahrt. Die aktuelle Zeit läge beim Speichern
// schon in der Vergangenheit. Die Rechnung mit dem Instant überspringt die
// fehlende Stunde zu Beginn der Sommerzeit.
fun nextFullHour(
   now: Instant,
   timeZone: TimeZone,
): LocalDateTime {
   val time = now.toLocalDateTime(timeZone)
   val sinceFullHour =
      time.minute.minutes + time.second.seconds + time.nanosecond.nanoseconds
   return (now + 1.hours - sinceFullHour).toLocalDateTime(timeZone)
}

// Aus dem gespeicherten Instant wird ein Text in lokaler Zeit.
fun TDrive.toTDriveForm(timeZone: TimeZone): TDriveForm = TDriveForm(
   id = id,
   personId = personId,
   carId = carId,
   startInput = DateTimeText.format(start.toLocalDateTime(timeZone)),
   isCompleted = isCompleted,
)

// Erst Save entfernt Leerzeichen am Rand. Das Formular zeigt danach die
// bereinigten Werte.
fun TDriveForm.normalized(): TDriveForm = copy(
   startInput = startInput.trim(),
)

// Der Aufrufer hat das Formular vorher geprüft. Fehlt hier ein Wert, ist das
// ein Programmfehler.
fun TDriveForm.toTDrive(timeZone: TimeZone): TDrive = TDrive(
   id = id,
   personId = requireNotNull(personId) { "A test drive requires a driver." },
   carId = requireNotNull(carId) { "A test drive requires a car." },
   start = DateTimeText.parse(startInput).toInstant(timeZone),
   isCompleted = isCompleted,
)
