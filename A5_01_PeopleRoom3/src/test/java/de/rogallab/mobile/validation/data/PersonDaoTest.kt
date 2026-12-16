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
   fun insert_existingId_abortsAndKeepsOriginal() = runTest {
      dao.insert(person)

      try {
         dao.insert(person.copy(firstName = "Changed"))
         fail("ABORT must reject a duplicate primary key")
      }
      catch (_: SQLiteException) {
         // Room reports the primary key conflict.
      }

      assertEquals(1, dao.count())
      assertEquals(person, dao.findById(person.id))
   }

   @Test
   fun delete_existingPerson_returnsOneAndRemovesPerson() = runTest {
      dao.insert(person)

      assertEquals(1, dao.deleteById(person.id))
      assertNull(dao.findById(person.id))
   }

}
