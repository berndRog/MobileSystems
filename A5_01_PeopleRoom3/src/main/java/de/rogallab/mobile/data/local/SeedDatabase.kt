package de.rogallab.mobile.data.local

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

class SeedDatabase(
   private val _seed: Seed,
) : RoomDatabase.Callback() {
   // Room ruft onCreate nur beim Anlegen der Datenbank auf. Eine später
   // geleerte Tabelle bleibt deshalb leer.
   override suspend fun onCreate(connection: SQLiteConnection) {
      // Ein DAO-Aufruf würde die Datenbank hier erneut öffnen.
      // Deshalb nutzt der Callback die vorhandene Verbindung.
      // Platzhalter trennen die Werte vom SQL-Text.
      connection.prepare(
         "INSERT INTO Person (id, firstName, lastName, email, phone, imagePath) VALUES (?, ?, ?, ?, ?, ?)",
      ).use { statement ->
         _seed.createPersonDtos().forEach { person ->
            // Die Schleife suspendiert nicht.
            // Sie prüft den Abbruch deshalb selbst.
            coroutineContext.ensureActive()
            statement.bindText(1, person.id)
            statement.bindText(2, person.firstName)
            statement.bindText(3, person.lastName)
            statement.bindNullableText(4, person.email)
            statement.bindNullableText(5, person.phone)
            statement.bindNullableText(6, person.imagePath)
            statement.step()
            // reset bereitet das Statement auf die nächste Person vor.
            statement.reset()
         }
      }
      coroutineContext.ensureActive()
   }

   private fun SQLiteStatement.bindNullableText(index: Int, value: String?) {
      if (value == null) bindNull(index) else bindText(index, value)
   }
}

/*
 * Didaktik
 * Beim ersten Start legt Room die Datenbank an und ruft onCreate auf. Der
 * Callback fügt dabei die Beispieldaten ein. Bei jedem weiteren Start öffnet
 * Room nur die vorhandene Datei.
 *
 * Schema und Beispieldaten entstehen in derselben Transaktion. Scheitert das
 * Einfügen, bleibt keine halb gefüllte Datenbank zurück. Die Bilddateien
 * gehören nicht zu dieser Transaktion.
 *
 * Der Callback arbeitet mit SQL statt mit dem DAO. Die Fragezeichen im SQL
 * sind Platzhalter. Die Werte gelangen dadurch nie in den SQL-Text.
 *
 * Lernziele
 * - Sie können erklären, wann Room die Beispieldaten anlegt.
 * - Sie können Werte sicher an ein SQL-Statement binden.
 */
