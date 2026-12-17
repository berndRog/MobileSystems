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
   private val database: AppDatabase = inMemoryDatabase()
   private val seller = personDto("seller", "Ada", "Lovelace")
   private val driver = personDto("driver", "Grace", "Hopper")
   private val golf = carDto("c1", seller.id, "Golf")

   @After fun close() = database.close()

   @Test fun aPersonWithACarCannotBeDeleted() = runTest {
      database.personDao().insert(seller)
      database.carDao().insert(golf)

      val result = PersonRepository(database.personDao()).remove(seller.id)

      assertTrue(result.isFailure)
      assertNotNull(database.personDao().findById(seller.id))
   }

   @Test fun aCarWithATestDriveCannotBeDeleted() = runTest {
      database.personDao().insert(listOf(seller, driver))
      database.carDao().insert(golf)
      database.tDriveDao().insert(tDriveDto("d1", driver.id, golf.id))

      val result = CarRepository(database.carDao()).remove(golf.id)

      assertTrue(result.isFailure)
      assertNotNull(database.carDao().findById(golf.id))
   }

   @Test fun theSameTestDriveCannotBeCreatedTwice() = runTest {
      database.personDao().insert(listOf(seller, driver))
      database.carDao().insert(golf)
      val repository = TDriveRepository(database.tDriveDao())
      val start = Instant.parse("2026-08-04T12:30:00Z")
      val first = TDrive("d1", driver.id, golf.id, start, isCompleted = false)

      assertTrue(repository.create(first).isSuccess)
      // Same driver, car and start, but a new id.
      val result = repository.create(first.copy(id = "d2"))

      assertTrue(result.isFailure)
      assertEquals(1, database.tDriveDao().count())
   }
}
