package de.rogallab.mobile.peopledata.data.local.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import de.rogallab.mobile.peopledata.data.local.IPersonDao
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import de.rogallab.mobile.shared.data.local.database.InstantIsoStringConverters

/**
 * Room-Datenbank für die Tabelle Person. Registriert den ISO-Text-Converter
 * für Instant-Werte. Der DAO steht über [createPersonDao] zur Verfügung.
 */
@Database(
   entities = [
      PersonDto::class
   ],
   version = 1,
   exportSchema = false
)

@ColumnTypeConverters(
   InstantIsoStringConverters::class
)
abstract class AppDatabasePerson : RoomDatabase() {
   abstract fun createPersonDao(): IPersonDao
}
