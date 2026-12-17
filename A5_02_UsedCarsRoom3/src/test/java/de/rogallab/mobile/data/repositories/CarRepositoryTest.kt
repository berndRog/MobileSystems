package de.rogallab.mobile.data.repositories

import android.app.Application
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.testing.inMemoryDatabase
import de.rogallab.mobile.testing.personDto
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CarRepositoryTest {
   private val database: AppDatabase = inMemoryDatabase()
   private val repository = CarRepository(database.carDao())
   private val golf = Car(manufacturer = "VW", model = "Golf", price = 12000,
      imagePaths = listOf("/images/1.jpg", "/images/2.jpg"), id = "c1", personId = "p1")

   @Before fun insertSeller() = runTest {
      database.personDao().insert(personDto("p1", "Ada", "Lovelace"))
   }

   @After fun close() = database.close()

   @Test fun createStoresTheCarWithSellerAndImageOrder() = runTest {
      assertEquals(Unit, repository.create(golf).getOrThrow())

      assertEquals(golf, repository.findById(golf.id).getOrThrow())
   }

   @Test fun updateChangesTheStoredCar() = runTest {
      repository.create(golf).getOrThrow()
      val changed = golf.copy(price = 9900, imagePaths = listOf("/images/2.jpg"))

      assertEquals(Unit, repository.update(changed).getOrThrow())

      assertEquals(changed, repository.findById(golf.id).getOrThrow())
   }

   @Test fun removeDeletesTheCar() = runTest {
      repository.create(golf).getOrThrow()

      assertEquals(Unit, repository.remove(golf.id).getOrThrow())

      assertNull(repository.findById(golf.id).getOrThrow())
      // A second remove finds no row and reports a failure.
      assertEquals(true, repository.remove(golf.id).isFailure)
   }
}
