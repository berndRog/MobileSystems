package de.rogallab.mobile.data.local.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.ICarDao
import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.ITDriveDao
import de.rogallab.mobile.data.local.dtos.CarDto
import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.data.local.dtos.TDriveDto
import de.rogallab.mobile.shared.data.local.database.InstantEpochConverters

@Database(
   entities = [PersonDto::class, CarDto::class, TDriveDto::class],
   version = Globals.databaseVersion,
   exportSchema = false,
)
// SQLite kennt weder List noch Instant. Die Converter übersetzen beide.
@ColumnTypeConverters(
   StringListColumnConverter::class,
   InstantEpochConverters::class,
)
abstract class AppDatabase : RoomDatabase() {
   abstract fun personDao(): IPersonDao
   abstract fun carDao(): ICarDao
   abstract fun tDriveDao(): ITDriveDao
}

/*
 * Didaktik
 * Eine Datenbank enthält hier drei Tabellen. Jede Tabelle hat ein eigenes DAO.
 * Alle DAOs teilen dieselbe Datenbank. Nur deshalb kann Room Fremdschlüssel
 * prüfen und Tabellen mit einem JOIN verbinden.
 *
 * Room erzeugt die Implementierungen von AppDatabase und den DAOs beim
 * Kompilieren mit KSP.
 *
 * Lernziele
 * - Sie können mehrere Tabellen und DAOs einer Datenbank zuordnen.
 */
