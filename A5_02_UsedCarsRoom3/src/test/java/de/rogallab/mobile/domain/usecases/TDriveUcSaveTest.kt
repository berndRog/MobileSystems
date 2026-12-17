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
   private val repository = FakeTDriveRepository()
   private val save = TDriveUcSave(_repository = repository)
   // The golf is booked at 15:00.
   private val booked = TDrive(
      id = "d1",
      personId = "p1",
      carId = "golf",
      start = Instant.parse("2026-08-04T15:00:00Z"),
      isCompleted = false,
   )

   init {
      repository.drives = listOf(booked)
   }

   private fun request(shift: Duration) =
      booked.copy(id = "d2", personId = "p2", start = booked.start + shift)

   @Test fun thirtyMinutesBeforeAndAfterAreRejectedWithoutWrite() = runTest {
      for (shift in listOf((-30).minutes, 30.minutes)) {
         val result = save(request(shift), isNew = true)

         val booked = result.exceptionOrNull() as CarAlreadyBookedException
         assertEquals(Instant.parse("2026-08-04T15:31:00Z"), booked.freeFrom)
      }
      assertTrue(repository.created.isEmpty())
   }

   @Test fun severalBookingsInARowAreSkipped() = runTest {
      val second = booked.copy(id = "d3", start = Instant.parse("2026-08-04T15:31:00Z"))
      repository.drives = listOf(second, booked)

      val result = save(request(10.minutes), isNew = true)

      val failure = result.exceptionOrNull() as CarAlreadyBookedException
      assertEquals(Instant.parse("2026-08-04T16:02:00Z"), failure.freeFrom)
      assertTrue(repository.created.isEmpty())
   }

   @Test fun thirtyOneMinutesBeforeAndAfterAreAllowed() = runTest {
      for (shift in listOf((-31).minutes, 31.minutes)) {
         assertTrue(save(request(shift), isNew = true).isSuccess)
      }
      assertEquals(2, repository.created.size)
   }

   @Test fun anotherCarAtTheSameTimeIsAllowed() = runTest {
      val other = request(Duration.ZERO).copy(carId = "polo")

      assertTrue(save(other, isNew = true).isSuccess)
      assertEquals(listOf(other), repository.created)
   }

   @Test fun changingTheOwnTestDriveIsAllowed() = runTest {
      val changed = booked.copy(start = booked.start + 10.minutes)

      assertTrue(save(changed, isNew = false).isSuccess)
      assertEquals(listOf(changed), repository.updated)
   }
}
