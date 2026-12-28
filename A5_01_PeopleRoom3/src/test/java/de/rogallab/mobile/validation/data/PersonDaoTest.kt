package de.rogallab.mobile.validation.data

import de.rogallab.mobile.data.*

import android.app.Application
import androidx.room3.Room
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.dtos.PersonDto
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
   fun insert_existingId_abortsAndKeepsOriginal() = runTest {
      _dao.insert(_person)

      try {
         _dao.insert(_person.copy(firstName = "Changed"))
         fail("ABORT must reject a duplicate primary key")
      }
      catch (_: SQLiteException) {
         // Room reports the primary key conflict.
      }

      assertEquals(1, _dao.count())
      assertEquals(_person, _dao.findById(_person.id))
   }

   @Test
   fun delete_existingPerson_returnsOneAndRemovesPerson() = runTest {
      _dao.insert(_person)

      assertEquals(1, _dao.deleteById(_person.id))
      assertNull(_dao.findById(_person.id))
   }

}
