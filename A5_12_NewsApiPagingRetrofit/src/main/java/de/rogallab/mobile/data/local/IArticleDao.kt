package de.rogallab.mobile.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import de.rogallab.mobile.data.local.dtos.ArticleRoomDto
import kotlinx.coroutines.flow.Flow

@Dao
interface IArticleDao {
   // Room führt die Abfrage bei jeder Änderung der Article-Tabelle erneut aus.
   @Query("SELECT * FROM Article ORDER BY publishedAt DESC")
   fun observeAll(): Flow<List<ArticleRoomDto>>

   // Ersetzen bei Konflikten macht das Speichern derselben Artikel-ID idempotent.
   @Insert(onConflict = OnConflictStrategy.REPLACE)
   suspend fun save(articleDto: ArticleRoomDto): Long

   // Die URL ist der Primary Key und identifiziert damit die zu löschende Zeile.
   @Query("DELETE FROM Article WHERE url = :url")
   suspend fun remove(url: String): Int
}

/*
 * Didaktik und Lernziele
 *
 * - Das DAO enthält ausschließlich Room-Zugriffe auf ArticleRoomDto. Die sortierte
 *   Abfrage ist als Flow dauerhaft beobachtbar.
 *
 * - OnConflictStrategy.REPLACE erlaubt das erneute Speichern desselben Artikels,
 *   ohne einen zweiten Datensatz anzulegen.
 *
 * Lernziele:
 *
 * - SQL-Abfragen und Schreiboperationen in einem DAO kapseln.
 * - Reaktive Room-Abfragen und Primärschlüsselverhalten verstehen.
 */
