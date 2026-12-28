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
   private val _database: AppDatabase = inMemoryDatabase()
   private val _repository = CarRepository(_database.carDao())
   private val _golf = Car(manufacturer = "VW", model = "Golf", price = 12000,
      imagePaths = listOf("/images/1.jpg", "/images/2.jpg"), id = "c1", personId = "p1")

   @Before fun insertSeller() = runTest {
      _database.personDao().insert(personDto("p1", "Ada", "Lovelace"))
   }

   @After fun close() = _database.close()

   @Test fun createStoresTheCarWithSellerAndImageOrder() = runTest {
      assertEquals(Unit, _repository.create(_golf).getOrThrow())

      assertEquals(_golf, _repository.findById(_golf.id).getOrThrow())
   }

   @Test fun updateChangesTheStoredCar() = runTest {
      _repository.create(_golf).getOrThrow()
      val changed = _golf.copy(price = 9900, imagePaths = listOf("/images/2.jpg"))

      assertEquals(Unit, _repository.update(changed).getOrThrow())

      assertEquals(changed, _repository.findById(_golf.id).getOrThrow())
   }

   @Test fun removeDeletesTheCar() = runTest {
      _repository.create(_golf).getOrThrow()

      assertEquals(Unit, _repository.remove(_golf.id).getOrThrow())

      assertNull(_repository.findById(_golf.id).getOrThrow())
      // A second remove finds no row and reports a failure.
      assertEquals(true, _repository.remove(_golf.id).isFailure)
   }
}
