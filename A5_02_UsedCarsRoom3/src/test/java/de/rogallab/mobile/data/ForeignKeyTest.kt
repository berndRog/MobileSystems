package de.rogallab.mobile.data

import android.app.Application
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.repositories.CarRepository
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.data.repositories.TDriveRepository
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.testing.carDto
import de.rogallab.mobile.testing.inMemoryDatabase
import de.rogallab.mobile.testing.personDto
import de.rogallab.mobile.testing.tDriveDto
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

// RESTRICT keeps referenced rows. The repositories report the rejection
// as Result.failure.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ForeignKeyTest {
   private val _database: AppDatabase = inMemoryDatabase()
   private val _seller = personDto("seller", "Ada", "Lovelace")
   private val _driver = personDto("driver", "Grace", "Hopper")
   private val _golf = carDto("c1", _seller.id, "Golf")

   @After fun close() = _database.close()

   @Test fun aPersonWithACarCannotBeDeleted() = runTest {
      _database.personDao().insert(_seller)
      _database.carDao().insert(_golf)

      val result = PersonRepository(_database.personDao()).remove(_seller.id)

      assertTrue(result.isFailure)
      assertNotNull(_database.personDao().findById(_seller.id))
   }

   @Test fun aCarWithATestDriveCannotBeDeleted() = runTest {
      _database.personDao().insert(listOf(_seller, _driver))
      _database.carDao().insert(_golf)
      _database.tDriveDao().insert(tDriveDto("d1", _driver.id, _golf.id))

      val result = CarRepository(_database.carDao()).remove(_golf.id)

      assertTrue(result.isFailure)
      assertNotNull(_database.carDao().findById(_golf.id))
   }

   @Test fun aCarCannotHaveTwoTestDrivesAtTheSameTime() = runTest {
      _database.personDao().insert(listOf(_seller, _driver))
      _database.carDao().insert(_golf)
      val repository = TDriveRepository(_database.tDriveDao())
      val start = Instant.parse("2026-08-04T12:30:00Z")
      val first = TDrive("d1", _driver.id, _golf.id, start, isCompleted = false)

      assertTrue(repository.create(first).isSuccess)
      // Another person books the same car at the same start.
      val sameTime = repository.create(first.copy(id = "d2", personId = _seller.id))

      assertTrue(sameTime.isFailure)
      assertEquals(1, _database.tDriveDao().count())

      // The same car at another start is allowed.
      val otherTime = repository.create(
         first.copy(id = "d3", personId = _seller.id, start = Instant.parse("2026-08-04T14:00:00Z")),
      )

      assertTrue(otherTime.isSuccess)
      assertEquals(2, _database.tDriveDao().count())
   }
}
