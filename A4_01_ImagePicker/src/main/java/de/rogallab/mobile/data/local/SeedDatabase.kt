package de.rogallab.mobile.data.local

import androidx.room3.RoomDatabase
import de.rogallab.mobile.data.mapping.toPersonDto
import de.rogallab.mobile.shared.data.local.IPersonDao

import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlin.coroutines.cancellation.CancellationException

class SeedDatabase(
   private val _personDao: IPersonDao,
   private val _database: RoomDatabase,
   private val _seed: Seed,
) {

   suspend fun seedPerson(): Boolean {
      try {
         _personDao.count().let { count ->
            if (count > 0) {
               Alog.d("<-SeedDatabase", "seed: Database already seeded")
               return false
            }
         }
         _database.clearAllTables()

         _seed.createPeopleList()
         for (person in _seed.people) {
            _personDao.insert(person.toPersonDto())
         }
         return true
      }
      catch (cancelled: CancellationException) { throw cancelled }
      catch (exception: Exception) {
         Alog.e("<-SeedDatabase", "seed: ${exception.message}")
      }
      return false
   }
}
