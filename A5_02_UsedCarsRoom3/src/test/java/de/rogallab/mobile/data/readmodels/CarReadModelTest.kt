package de.rogallab.mobile.data.readmodels

import android.app.Application
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.testing.carDto
import de.rogallab.mobile.testing.inMemoryDatabase
import de.rogallab.mobile.testing.personDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CarReadModelTest {
   private val _database: AppDatabase = inMemoryDatabase()

   @After fun close() = _database.close()

   // The LEFT JOIN adds the seller name and keeps a car without seller.
   @Test fun listItemsJoinTheSellerName() = runTest {
      _database.personDao().insert(personDto("p1", "Ada", "Lovelace"))
      _database.carDao().insert(listOf(
         carDto("c1", "p1", "Golf", imagePaths = listOf("/a.jpg", "/b.jpg")),
         carDto("c2", null, "Polo"),
      ))
      val readModel = CarReadModel(_database.carDao(), Dispatchers.IO)

      val items = readModel.observeListItems().first().getOrThrow()

      assertEquals(
         listOf(
            CarListItem("c1", "VW Golf", "/a.jpg", 12000, "Ada Lovelace"),
            CarListItem("c2", "VW Polo", null, 12000, null),
         ),
         items,
      )
   }
}
