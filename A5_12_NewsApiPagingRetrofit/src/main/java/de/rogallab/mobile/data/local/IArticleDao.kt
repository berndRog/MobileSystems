package de.rogallab.mobile.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import de.rogallab.mobile.data.local.dtos.ArticleRoomDto
import kotlinx.coroutines.flow.Flow

@Dao
interface IArticleDao {
   // Room sendet nach jedem Write eine neue Liste.
   @Query("SELECT * FROM Article ORDER BY publishedAt DESC")
   fun observeAll(): Flow<List<ArticleRoomDto>>

   // Wer einen Artikel noch einmal speichert, ersetzt die vorhandene Zeile.
   @Insert(onConflict = OnConflictStrategy.REPLACE)
   suspend fun save(articleDto: ArticleRoomDto): Long

   @Query("DELETE FROM Article WHERE url = :url")
   suspend fun remove(url: String): Int
}

/*
 * Didaktik
 * Das DAO beschreibt den Zugriff auf die Tabelle. Room erzeugt die
 * Implementierung und prüft das SQL schon beim Kompilieren.
 *
 * Die URL ist der Primary Key. Ein Artikel steht deshalb höchstens einmal in
 * der Tabelle. Mit REPLACE ist ein zweites Speichern kein Fehler. Bei Personen
 * in A5_01 schützt ABORT dagegen eine vorhandene Zeile.
 *
 * remove gibt die Zahl der gelöschten Zeilen zurück. Das Repository erkennt
 * daran, ob der Write gewirkt hat.
 *
 * Lernziele
 * - Sie können für eine Abfrage zwischen Flow und suspend wählen.
 * - Sie können zwischen REPLACE und ABORT begründet entscheiden.
 */
