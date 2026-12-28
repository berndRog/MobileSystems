package de.rogallab.mobile.domain.usecases

import de.rogallab.mobile.domain.CarAlreadyBookedException
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.testing.FakeTDriveRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TDriveUcSaveTest {
   private val _repository = FakeTDriveRepository()
   private val _save = TDriveUcSave(_repository = _repository)
   // The golf is booked at 15:00.
   private val _booked = TDrive(
      id = "d1",
      personId = "p1",
      carId = "golf",
      start = Instant.parse("2026-08-04T15:00:00Z"),
      isCompleted = false,
   )

   init {
      _repository.drives = listOf(_booked)
   }

   private fun request(shift: Duration) =
      _booked.copy(id = "d2", personId = "p2", start = _booked.start + shift)

   @Test fun thirtyMinutesBeforeAndAfterAreRejectedWithoutWrite() = runTest {
      for (shift in listOf((-30).minutes, 30.minutes)) {
         val result = _save(request(shift), isNew = true)

         val booked = result.exceptionOrNull() as CarAlreadyBookedException
         assertEquals(Instant.parse("2026-08-04T15:31:00Z"), booked.freeFrom)
      }
      assertTrue(_repository.created.isEmpty())
   }

   @Test fun severalBookingsInARowAreSkipped() = runTest {
      val second = _booked.copy(id = "d3", start = Instant.parse("2026-08-04T15:31:00Z"))
      _repository.drives = listOf(second, _booked)

      val result = _save(request(10.minutes), isNew = true)

      val failure = result.exceptionOrNull() as CarAlreadyBookedException
      assertEquals(Instant.parse("2026-08-04T16:02:00Z"), failure.freeFrom)
      assertTrue(_repository.created.isEmpty())
   }

   @Test fun thirtyOneMinutesBeforeAndAfterAreAllowed() = runTest {
      for (shift in listOf((-31).minutes, 31.minutes)) {
         assertTrue(_save(request(shift), isNew = true).isSuccess)
      }
      assertEquals(2, _repository.created.size)
   }

   @Test fun anotherCarAtTheSameTimeIsAllowed() = runTest {
      val other = request(Duration.ZERO).copy(carId = "polo")

      assertTrue(_save(other, isNew = true).isSuccess)
      assertEquals(listOf(other), _repository.created)
   }

   @Test fun changingTheOwnTestDriveIsAllowed() = runTest {
      val changed = _booked.copy(start = _booked.start + 10.minutes)

      assertTrue(_save(changed, isNew = false).isSuccess)
      assertEquals(listOf(changed), _repository.updated)
   }
}
