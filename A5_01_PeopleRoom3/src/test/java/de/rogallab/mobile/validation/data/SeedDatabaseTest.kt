package de.rogallab.mobile.validation.data

import android.app.Application
import android.content.Context
import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.data.local.Seed
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.SeedDatabase
import de.rogallab.mobile.testing.FakeImageFileStorage
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

// Der Test öffnet dieselbe Datei erneut und prüft, dass Room onCreate
// dabei nicht wiederholt.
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

   private suspend fun assertCounts(people: Int) {
      assertEquals(people, database.personDao().count())
   }

   @After
   fun tearDown() {
      if (::database.isInitialized) database.close()
      context.deleteDatabase(name)
   }

   @Test
   fun firstCreation_persistsOriginalPersonSeed() = runTest {
      open()
      requestOpen()
      assertCounts(26)
      seed.createPersonDtos().forEach {
         assertEquals(it, database.personDao().findById(it.id))
      }
   }

   @Test
   fun closeAndReopen_doesNotRepeatSeed() = runTest {
      open()
      requestOpen()
      database.close()
      open()
      requestOpen()
      assertCounts(26)
   }

}
