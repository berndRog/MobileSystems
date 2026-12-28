package de.rogallab.mobile.data.readmodels

import android.app.Application
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.testing.carDto
import de.rogallab.mobile.testing.inMemoryDatabase
import de.rogallab.mobile.testing.personDto
import de.rogallab.mobile.testing.tDriveDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TDriveReadModelTest {
   private val _database: AppDatabase = inMemoryDatabase()

   @After fun close() = _database.close()

   // The JOIN adds the names of driver and car to every test drive.
   @Test fun listItemsJoinDriverAndCarNames() = runTest {
      _database.personDao().insert(listOf(
         personDto("seller", "Ada", "Lovelace"),
         personDto("driver", "Grace", "Hopper"),
      ))
      _database.carDao().insert(carDto("c1", "seller", "Golf"))
      _database.tDriveDao().insert(tDriveDto("d1", "driver", "c1"))
      val readModel = TDriveReadModel(_database.tDriveDao(), Dispatchers.IO)

      val items = readModel.observeListItems().first().getOrThrow()

      assertEquals(
         listOf(TDriveListItem("d1", "Grace Hopper", "VW Golf",
            Instant.parse("2026-08-04T12:30:00Z"), isCompleted = false)),
         items,
      )
   }
}
