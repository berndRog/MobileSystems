package de.rogallab.mobile.data.local.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.local.IArticleDao
import de.rogallab.mobile.data.local.dtos.ArticleRoomDto

@Database(
   entities = [ArticleRoomDto::class],
   version = Globals.databaseVersion,
   exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
   abstract fun createArticleDao(): IArticleDao
}

/*
 * Didaktik
 * Room erzeugt die Implementierungen von AppDatabase und IArticleDao beim
 * Kompilieren mit KSP. Das Schema liegt in diesem Projekt. So ist die ganze
 * Room-Schicht an einer Stelle sichtbar.
 *
 * Lernziele
 * - Sie können Entity, DAO und Datenbank der Room-Schicht zuordnen.
 */
