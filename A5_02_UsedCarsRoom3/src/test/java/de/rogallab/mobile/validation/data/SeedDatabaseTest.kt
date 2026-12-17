package de.rogallab.mobile.validation.data

import android.app.Application
import android.content.Context
import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.data.local.Seed
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.database.SeedDatabase
import de.rogallab.mobile.testing.FakeImageFileStorage
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

// The test opens the same file again.
// Room must not repeat onCreate.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SeedDatabaseTest {
   private val context = ApplicationProvider.getApplicationContext<Context>()
   private val name = "seed-${UUID.randomUUID()}.db"
   private val seed = Seed(FakeImageFileStorage())
   private lateinit var database: AppDatabase

   private fun open() {
      database = Room.databaseBuilder<AppDatabase>(context, name)
         .setDriver(AndroidSQLiteDriver())
         .addCallback(SeedDatabase(seed))
         .build()
   }

   private suspend fun requestOpen() {
      database.useReaderConnection { }
   }

   private suspend fun assertCounts(people: Int, cars: Int, tDrives: Int) {
      assertEquals(people, database.personDao().count())
      assertEquals(cars, database.carDao().count())
      assertEquals(tDrives, database.tDriveDao().count())
   }

   @After
   fun tearDown() {
      if (::database.isInitialized) database.close()
      context.deleteDatabase(name)
   }

   @Test
   fun firstCreation_persistsOriginalSeedWithValidForeignKeys() = runTest {
      open()
      requestOpen()
      assertCounts(26, 7, 3)
      seed.createPersonDtos().forEach {
         assertEquals(it, database.personDao().findById(it.id))
      }
      seed.createCarDtos().forEach {
         assertEquals(it, database.carDao().findById(it.id))
      }
      seed.createsTestDriveDtos().forEach {
         assertEquals(it, database.tDriveDao().findById(it.id))
      }
      database.useReaderConnection { connection ->
         // No row references a missing person or car.
         connection.usePrepared("PRAGMA foreign_key_check") { assertFalse(it.step()) }
         connection.usePrepared("PRAGMA foreign_keys") {
            assertTrue(it.step())
            assertEquals(1L, it.getLong(0))
         }
      }
   }

   @Test
   fun closeAndReopen_doesNotRepeatSeed() = runTest {
      open()
      requestOpen()
      database.close()
      open()
      requestOpen()
      assertCounts(26, 7, 3)
   }
}
