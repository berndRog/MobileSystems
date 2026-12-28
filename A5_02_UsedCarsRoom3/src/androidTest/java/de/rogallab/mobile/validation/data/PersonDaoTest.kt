package de.rogallab.mobile.validation.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.dtos.PersonDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonDaoTest {
   private lateinit var _database: AppDatabase
   private lateinit var _dao: IPersonDao

   @Before fun setup() {
      _database = Room.inMemoryDatabaseBuilder(
         ApplicationProvider.getApplicationContext(), AppDatabase::class.java,
      ).setDriver(BundledSQLiteDriver()).allowMainThreadQueries().build()
      _dao = _database.personDao()
   }
   @After fun tearDown() { _database.close() }

   @Test fun insertAndObserveAll_returnsSortedPeople() = runTest {
      _dao.insert(listOf(
         PersonDto("2", "Grace", "Hopper", "grace.hopper@example.org", null, null),
         PersonDto("1", "Ada", "Lovelace", "ada.lovelace@example.org", null, null),
      ))
      val people = _dao.observeAll().first()
      assertEquals(listOf("Hopper", "Lovelace"), people.map(PersonDto::lastName))
   }
}
