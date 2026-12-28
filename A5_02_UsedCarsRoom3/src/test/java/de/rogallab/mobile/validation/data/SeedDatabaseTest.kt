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
   private val _context = ApplicationProvider.getApplicationContext<Context>()
   private val _name = "seed-${UUID.randomUUID()}.db"
   private val _seed = Seed(FakeImageFileStorage())
   private lateinit var _database: AppDatabase

   private fun open() {
      _database = Room.databaseBuilder<AppDatabase>(_context, _name)
         .setDriver(AndroidSQLiteDriver())
         .addCallback(SeedDatabase(_seed))
         .build()
   }

   private suspend fun requestOpen() {
      _database.useReaderConnection { }
   }

   private suspend fun assertCounts(people: Int, cars: Int, tDrives: Int) {
      assertEquals(people, _database.personDao().count())
      assertEquals(cars, _database.carDao().count())
      assertEquals(tDrives, _database.tDriveDao().count())
   }

   @After
   fun tearDown() {
      if (::_database.isInitialized) _database.close()
      _context.deleteDatabase(_name)
   }

   @Test
   fun firstCreation_persistsOriginalSeedWithValidForeignKeys() = runTest {
      open()
      requestOpen()
      assertCounts(26, 7, 3)
      _seed.createPersonDtos().forEach {
         assertEquals(it, _database.personDao().findById(it.id))
      }
      _seed.createCarDtos().forEach {
         assertEquals(it, _database.carDao().findById(it.id))
      }
      _seed.createsTestDriveDtos().forEach {
         assertEquals(it, _database.tDriveDao().findById(it.id))
      }
      _database.useReaderConnection { connection ->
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
      _database.close()
      open()
      requestOpen()
      assertCounts(26, 7, 3)
   }
}
