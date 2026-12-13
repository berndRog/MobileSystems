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
   // Room stellt die generierte DAO-Implementierung über die Datenbank bereit.
   abstract fun createArticleDao(): IArticleDao
}

/*
 * Didaktik und Lernziele
 *
 * - AppDatabase beschreibt die lokale Room-Datenbank dieses Moduls mit ihrer
 *   Entity und stellt den Einstieg zum generierten Article-DAO bereit.
 *
 * Lernziele:
 *
 * - Entity, Datenbankversion und DAO in einer RoomDatabase zusammenführen.
 * - Generierte Room-Implementierungen über abstrakte Verträge beziehen.
 */
