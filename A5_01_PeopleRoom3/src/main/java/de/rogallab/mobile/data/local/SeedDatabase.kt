package de.rogallab.mobile.data.local

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/**
 * Fügt Beispieldaten innerhalb der Room-Erstellungstransaktion ein.
 * Beim Öffnen einer bestehenden Datenbank läuft onCreate auch bei leerer
 * Tabelle nicht erneut.
 */
class SeedDatabase(
   private val _seed: Seed
) : RoomDatabase.Callback() {
   override suspend fun onCreate(connection: SQLiteConnection) {
      // Der Callback verwendet die bereits geöffnete Verbindung. Ein DAO-Aufruf
      // würde die Datenbank erneut öffnen.
      // Platzhalter binden Namen und Pfade als Werte an das
      // vorbereitete SQL-Statement.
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
            // Nach reset können die Spalten für die nächste
            // Zeile gebunden werden.
            statement.reset()
         }
      }
      coroutineContext.ensureActive()
   }

   // Fehlende Werte werden als SQL NULL gebunden.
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
