package de.rogallab.mobile.peopledata.data.local

import androidx.room3.RoomDatabase
import de.rogallab.mobile.shared.domain.utilities.Alog
import kotlin.coroutines.cancellation.CancellationException

class SeedDatabase(
   private val _personDao: IPersonDao,
   private val _database: RoomDatabase,
   private val _seed: Seed,
) {
   // Das Seeding läuft bei jedem Start. Nur eine leere Tabelle wird gefüllt.
   suspend fun seedPeople(withDetails: Boolean): Boolean {
      try {
         if (_personDao.count() > 0) {
            Alog.d("<-SeedDatabase", "seed: Database already seeded")
            return false
         }
         _database.clearAllTables()

         val people = _seed.createPeople(withDetails = withDetails)
         for (person in people) {
            _personDao.insert(person)
         }
         return true
      }
      catch (cancelled: CancellationException) { throw cancelled }
      catch (exception: Exception) {
         Alog.e("<-SeedDatabase", "seed: ${exception.message}")
         return false
      }
   }
}

/*
 * Didaktik
 * Die App startet das Seeding in PeopleData. Bei jedem Start zählt
 * SeedDatabase zuerst die Personen. Wer alle Personen löscht, erhält
 * beim nächsten Start wieder Beispieldaten.
 *
 * Jede Person ist ein eigener Write. Endet die App mitten im Seeding, bleibt
 * die Liste unvollständig. Der nächste Start ergänzt sie nicht, denn die
 * Tabelle ist dann nicht mehr leer.
 *
 * Lernziele
 * - Sie können eine leere Datenbank über ein DAO mit Beispieldaten füllen.
 */
