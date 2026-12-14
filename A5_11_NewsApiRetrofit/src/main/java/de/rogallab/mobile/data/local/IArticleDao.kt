package de.rogallab.mobile.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import de.rogallab.mobile.data.local.dtos.ArticleRoomDto
import kotlinx.coroutines.flow.Flow

@Dao
interface IArticleDao {
   // Solange der Flow gesammelt wird, führt Room die Abfrage nach relevanten
   // Tabellenänderungen erneut aus.
   @Query("SELECT * FROM Article ORDER BY publishedAt DESC")
   fun observeAll(): Flow<List<ArticleRoomDto>>

   // REPLACE ersetzt bei gleicher URL den vorhandenen Datensatz.
   @Insert(onConflict = OnConflictStrategy.REPLACE)
   suspend fun save(articleDto: ArticleRoomDto): Long

   // Die URL ist der Primärschlüssel und bestimmt die zu löschende Zeile.
   @Query("DELETE FROM Article WHERE url = :url")
   suspend fun remove(url: String): Int
}

/*
 * Didaktik und Lernziele
 *
 * - Das DAO fragt ArticleRoomDto als Flow ab.
 *   Eine aktive Collection erhält nach Tabellenänderungen erneut
 *   die nach Veröffentlichungszeit sortierte Liste.
 *
 * - OnConflictStrategy.REPLACE erlaubt das erneute Speichern desselben
 *   Artikels, ohne einen zweiten Datensatz anzulegen.
 *
 * Lernziele:
 *
 * - SQL-Abfragen und Schreiboperationen in einem DAO kapseln.
 * - Reaktive Room-Abfragen und Primärschlüsselverhalten verstehen.
 */
