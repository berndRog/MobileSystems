package de.rogallab.mobile.validation.ui.tdrives.create_update

import de.rogallab.mobile.ui.tdrives.create_update.nextFullHour
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class NextFullHourTest {
   private val _berlin = TimeZone.of("Europe/Berlin")

   private fun next(now: String): LocalDateTime =
      nextFullHour(now = Instant.parse(now), timeZone = _berlin)

   @Test fun minutesAndSecondsAreRoundedUp() =
      assertEquals(LocalDateTime(2026, 10, 20, 15, 0), next("2026-10-20T12:20:45.5Z"))

   @Test fun aFullHourSuggestsTheNextOne() =
      assertEquals(LocalDateTime(2026, 10, 20, 15, 0), next("2026-10-20T12:00:00Z"))

   @Test fun halfPastElevenSuggestsMidnightOfTheNextDay() =
      assertEquals(LocalDateTime(2026, 10, 21, 0, 0), next("2026-10-20T21:30:00Z"))

   // At 01:30 the next full hour is 03:00, because 02:00 does not exist.
   @Test fun theMissingHourIsSkipped() =
      assertEquals(LocalDateTime(2026, 3, 29, 3, 0), next("2026-03-29T00:30:00Z"))
}
