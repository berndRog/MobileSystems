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
   private val database: AppDatabase = inMemoryDatabase()
   private val seller = personDto("seller", "Ada", "Lovelace")
   private val driver = personDto("driver", "Grace", "Hopper")
   private val golf = carDto("c1", seller.id, "Golf")
   private val passat = carDto("c2", seller.id, "Passat")
   private val polo = carDto("c3", driver.id, "Polo")

   @After fun close() = database.close()

   @Test fun findByPersonId_returnsOnlyTheCarsOfTheSeller() = runTest {
      database.personDao().insert(listOf(seller, driver))
      database.carDao().insert(listOf(golf, passat, polo))

      val cars = database.carDao().findByPersonId(seller.id)

      assertEquals(setOf(golf.id, passat.id), cars.map(CarDto::id).toSet())
   }

   @Test fun findByIdWithCars_returnsTheOneToManyMultimap() = runTest {
      database.personDao().insert(listOf(seller, driver))
      database.carDao().insert(listOf(golf, passat))

      val relation = database.personDao().findByIdWithCars(seller.id)

      assertEquals(setOf(seller), relation.keys)
      assertEquals(setOf(golf.id, passat.id), relation.getValue(seller).map(CarDto::id).toSet())
   }

   @Test fun sellerAndDriverFollowTheirSeparateRelations() = runTest {
      database.personDao().insert(listOf(seller, driver))
      database.carDao().insert(listOf(golf, passat))
      database.tDriveDao().insert(listOf(
         tDriveDto("d1", driver.id, golf.id),
         tDriveDto("d2", driver.id, passat.id, start = "2026-08-05T09:00:00Z"),
      ))

      // The driver sells nothing but has driven both cars (m:n).
      assertTrue(database.personDao().findByIdWithCars(driver.id).isEmpty())
      val driven = database.personDao().findWithTestDriveCars(driver.id)
      assertEquals(setOf(golf.id, passat.id), driven.getValue(driver).map(CarDto::id).toSet())
      // The seller has driven nothing.
      assertTrue(database.personDao().findWithTestDriveCars(seller.id).isEmpty())
   }
}
