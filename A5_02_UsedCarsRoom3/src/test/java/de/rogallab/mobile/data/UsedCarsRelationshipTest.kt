package de.rogallab.mobile.data

import android.app.Application
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.dtos.CarDto
import de.rogallab.mobile.testing.carDto
import de.rogallab.mobile.testing.inMemoryDatabase
import de.rogallab.mobile.testing.personDto
import de.rogallab.mobile.testing.tDriveDto
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// A person can sell cars (1:n) and drive cars (m:n over TDrive).
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class UsedCarsRelationshipTest {
   private val _database: AppDatabase = inMemoryDatabase()
   private val _seller = personDto("seller", "Ada", "Lovelace")
   private val _driver = personDto("driver", "Grace", "Hopper")
   private val _golf = carDto("c1", _seller.id, "Golf")
   private val _passat = carDto("c2", _seller.id, "Passat")
   private val _polo = carDto("c3", _driver.id, "Polo")

   @After fun close() = _database.close()

   @Test fun findByPersonId_returnsOnlyTheCarsOfTheSeller() = runTest {
      _database.personDao().insert(listOf(_seller, _driver))
      _database.carDao().insert(listOf(_golf, _passat, _polo))

      val cars = _database.carDao().findByPersonId(_seller.id)

      assertEquals(setOf(_golf.id, _passat.id), cars.map(CarDto::id).toSet())
   }

   @Test fun findByIdWithCars_returnsTheOneToManyMultimap() = runTest {
      _database.personDao().insert(listOf(_seller, _driver))
      _database.carDao().insert(listOf(_golf, _passat))

      val relation = _database.personDao().findByIdWithCars(_seller.id)

      assertEquals(setOf(_seller), relation.keys)
      assertEquals(setOf(_golf.id, _passat.id), relation.getValue(_seller).map(CarDto::id).toSet())
   }

   @Test fun sellerAndDriverFollowTheirSeparateRelations() = runTest {
      _database.personDao().insert(listOf(_seller, _driver))
      _database.carDao().insert(listOf(_golf, _passat))
      _database.tDriveDao().insert(listOf(
         tDriveDto("d1", _driver.id, _golf.id),
         tDriveDto("d2", _driver.id, _passat.id, start = "2026-08-05T09:00:00Z"),
      ))

      // The driver sells nothing but has driven both cars (m:n).
      assertTrue(_database.personDao().findByIdWithCars(_driver.id).isEmpty())
      val driven = _database.personDao().findWithTestDriveCars(_driver.id)
      assertEquals(setOf(_golf.id, _passat.id), driven.getValue(_driver).map(CarDto::id).toSet())
      // The seller has driven nothing.
      assertTrue(_database.personDao().findWithTestDriveCars(_seller.id).isEmpty())
   }
}
