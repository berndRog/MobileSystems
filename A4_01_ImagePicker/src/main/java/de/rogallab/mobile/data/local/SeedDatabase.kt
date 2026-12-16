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

   // Das Seeding läuft bei jedem Start. Nur eine leere Tabelle wird gefüllt.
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

/*
 * Didaktik
 * Die Datenbank gehört zu Shared. Die App füllt sie deshalb von außen über
 * das DAO. Bei jedem Start zählt sie zuerst die Personen. Wer alle Personen
 * löscht, erhält beim nächsten Start wieder Beispieldaten.
 *
 * Jede Person ist ein eigener Write. Endet die App mitten im Seeding, bleibt
 * die Liste unvollständig. Der nächste Start ergänzt sie nicht, denn die
 * Tabelle ist dann nicht mehr leer.
 *
 * Lernziele
 * - Sie können eine leere Datenbank über ein DAO mit Beispieldaten füllen.
 */
