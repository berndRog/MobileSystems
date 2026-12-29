package de.rogallab.mobile.data.local

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import de.rogallab.mobile.data.local.database.StringListColumnConverter
import de.rogallab.mobile.shared.data.local.database.InstantEpochConverters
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
      connection.prepare(
         // Autos verweisen auf Personen. Deshalb kommen sie danach.
         "INSERT INTO Car (id, manufacturer, model, price, imagePaths, personId) VALUES (?, ?, ?, ?, ?, ?)",
      ).use { statement ->
         _seed.createCarDtos().forEach { car ->
            coroutineContext.ensureActive()
            statement.bindText(1, car.id)
            statement.bindText(2, car.manufacturer)
            statement.bindText(3, car.model)
            if (car.price == null) statement.bindNull(4)
            else statement.bindLong(4, car.price.toLong())
            statement.bindText(5, StringListColumnConverter.toJson(car.imagePaths))
            statement.bindNullableText(6, car.personId)
            statement.step()
            statement.reset()
         }
      }
      connection.prepare(
         "INSERT INTO TDrive (id, personId, carId, start, isCompleted) VALUES (?, ?, ?, ?, ?)",
      ).use { statement ->
         _seed.createsTestDriveDtos().forEach { tDrive ->
            coroutineContext.ensureActive()
            statement.bindText(1, tDrive.id)
            statement.bindText(2, tDrive.personId)
            statement.bindText(3, tDrive.carId)
            statement.bindLong(4, requireNotNull(InstantEpochConverters.instantToEpoch(tDrive.start)))
            statement.bindLong(5, if (tDrive.isCompleted) 1L else 0L)
            statement.step()
            statement.reset()
         }
      }

      // Room prüft Fremdschlüssel erst nach dem Öffnen. Hier sucht
      // foreign_key_check selbst nach Fehlern in den Beispieldaten.
      connection.prepare("PRAGMA foreign_key_check").use { statement ->
         check(!statement.step()) { "Seed data contains invalid foreign key references" }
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
 * Die Reihenfolge folgt den Beziehungen: zuerst Personen, dann Autos, dann
 * Probefahrten. Jede Zeile verweist so nur auf vorhandene Zeilen.
 *
 * Schema und Beispieldaten entstehen in derselben Transaktion. Scheitert das
 * Einfügen, bleibt keine halb gefüllte Datenbank zurück. Die Bilddateien
 * gehören nicht zu dieser Transaktion.
 *
 * Lernziele
 * - Sie können erklären, wann Room die Beispieldaten anlegt.
 * - Sie können die Reihenfolge der Tabellen aus den Fremdschlüsseln ableiten.
 */
