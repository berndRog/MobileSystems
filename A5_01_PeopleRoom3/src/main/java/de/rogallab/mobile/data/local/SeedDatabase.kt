package de.rogallab.mobile.data.local

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/**
 * Seeds rows once, inside Room's database-creation transaction.
 * Reopening an existing database, including an intentionally empty one, skips onCreate.
 */
class SeedDatabase(
   private val _seed: Seed
) : RoomDatabase.Callback() {
   override suspend fun onCreate(connection: SQLiteConnection) {
      // DAOs would recursively open this database. Use Room's callback connection instead.
      // Placeholders bind values without interpolating names or paths into SQL.
      connection.prepare(
         "INSERT INTO Person (id, firstName, lastName, email, phone, imagePath) VALUES (?, ?, ?, ?, ?, ?)"
      ).use { statement ->
         _seed.createPersonDtos().forEach { person ->
            coroutineContext.ensureActive()
            statement.bindText(1, person.id)
            statement.bindText(2, person.firstName)
            statement.bindText(3, person.lastName)
            statement.bindNullableText(4, person.email)
            statement.bindNullableText(5, person.phone)
            statement.bindNullableText(6, person.imagePath)
            statement.step()
            // Reuse the prepared statement for the next row after binding every column.
            statement.reset()
         }
      }
      coroutineContext.ensureActive()
   }

   // Preserve absent optional values as SQL NULL rather than the text "null".
   private fun SQLiteStatement.bindNullableText(index: Int, value: String?) {
      if (value == null) bindNull(index) else bindText(index, value)
   }
}

/*
 * Didaktik und Lernziele
 *
 * Der Callback verwendet die von Room bereitgestellte Verbindung, damit kein
 * DAO-Zugriff das Öffnen derselben Datenbank rekursiv auslöst.
 * Schema, Seed-Zeilen und Datenbankversion gehören zur Erzeugungstransaktion.
 * Gebundene Parameter und explizites bindNull zeigen den SQL-Wertevertrag.
 * Cancellation wird während der Schleife geprüft; Dateiseiteneffekte sind
 * von der Datenbanktransaktion zu unterscheiden.
 */
