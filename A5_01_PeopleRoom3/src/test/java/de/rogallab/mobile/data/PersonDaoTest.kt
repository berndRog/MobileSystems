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
   private lateinit var _database: AppDatabase
   private lateinit var _dao: IPersonDao
   private val _person = PersonDto(
      id = "p1",
      firstName = "Ada",
      lastName = "Lovelace",
      email = null,
      phone = null,
      imagePath = null,
   )

   @Before
   fun setUp() {
      _database = Room.inMemoryDatabaseBuilder<AppDatabase>(
         ApplicationProvider.getApplicationContext<android.content.Context>(),
         AppDatabase::class.java,
      )
         .setDriver(AndroidSQLiteDriver())
         .build()
      _dao = _database.personDao()
   }

   @After
   fun tearDown() {
      _database.close()
   }

   @Test
   fun insert_returnsSQLiteRowIdAndPreservesBusinessId() = runTest {
      val rowId: Long = _dao.insert(_person)

      assertTrue(rowId > 0L)
      _database.useReaderConnection { connection ->
         connection.usePrepared("SELECT rowid FROM Person WHERE id = ?") { statement ->
            statement.bindText(1, _person.id)
            assertTrue(statement.step())
            assertEquals(rowId, statement.getLong(0))
         }
      }
      assertEquals(_person, _dao.findById(_person.id))
   }

   @Test
   fun update_existingPerson_returnsOneAndPersistsChanges() = runTest {
      _dao.insert(_person)
      val changed = _person.copy(firstName = "Augusta")

      assertEquals(1, _dao.update(changed))
      assertEquals(changed, _dao.findById(_person.id))
   }
   @Test
   fun observesTheUpdatedRoomProjection() = runTest {
      _dao.insert(_person)
      val readModel = PersonReadModel(_dao, Dispatchers.IO)
      readModel.observeListItems().test {
         assertEquals("Ada Lovelace", awaitItem().getOrThrow().single().fullName)
         _dao.update(_person.copy(firstName = "Augusta"))
         assertEquals("Augusta Lovelace", awaitItem().getOrThrow().single().fullName)
      }
   }
}
