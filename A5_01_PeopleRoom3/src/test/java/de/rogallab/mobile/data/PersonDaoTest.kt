package de.rogallab.mobile.data

import android.app.Application
import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.data.readmodels.PersonReadModel
import kotlinx.coroutines.Dispatchers
import app.cash.turbine.test
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.dtos.PersonDto
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonDaoTest {
   private lateinit var database: AppDatabase
   private lateinit var dao: IPersonDao
   private val person = PersonDto(
      id = "p1",
      firstName = "Ada",
      lastName = "Lovelace",
      email = null,
      phone = null,
      imagePath = null,
   )

   @Before
   fun setUp() {
      database = Room.inMemoryDatabaseBuilder<AppDatabase>(
         ApplicationProvider.getApplicationContext<android.content.Context>(),
         AppDatabase::class.java,
      )
         .setDriver(AndroidSQLiteDriver())
         .build()
      dao = database.personDao()
   }

   @After
   fun tearDown() {
      database.close()
   }

   @Test
   fun insert_returnsSQLiteRowIdAndPreservesBusinessId() = runTest {
      val rowId: Long = dao.insert(person)

      assertTrue(rowId > 0L)
      database.useReaderConnection { connection ->
         connection.usePrepared("SELECT rowid FROM Person WHERE id = ?") { statement ->
            statement.bindText(1, person.id)
            assertTrue(statement.step())
            assertEquals(rowId, statement.getLong(0))
         }
      }
      assertEquals(person, dao.findById(person.id))
   }

   @Test
   fun update_existingPerson_returnsOneAndPersistsChanges() = runTest {
      dao.insert(person)
      val changed = person.copy(firstName = "Augusta")

      assertEquals(1, dao.update(changed))
      assertEquals(changed, dao.findById(person.id))
   }
   @Test
   fun observesTheUpdatedRoomProjection() = runTest {
      dao.insert(person)
      val readModel = PersonReadModel(dao, Dispatchers.IO)
      readModel.observeListItems().test {
         assertEquals("Ada Lovelace", awaitItem().getOrThrow().single().fullName)
         dao.update(person.copy(firstName = "Augusta"))
         assertEquals("Augusta Lovelace", awaitItem().getOrThrow().single().fullName)
      }
   }
}
