package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Article
import kotlinx.coroutines.flow.Flow

interface IArticleRepository {
   // Liefert die lokal in Room gespeicherten Artikel als Flow.
   fun observeAll(): Flow<Result<List<Article>>>

   // Fügt einen Artikel lokal ein oder ersetzt den Datensatz mit derselben URL.
   suspend fun save(article: Article): Result<Unit>

   // Löscht den lokal gespeicherten Artikel anhand seiner URL.
   suspend fun remove(url: String): Result<Unit>
}

/*
 * Didaktik und Lernziele
 *
 * - Gespeicherte Artikel liegen lokal in Room und sind deshalb als Flow
 *   beobachtbar. Änderungen werden automatisch an die UI weitergegeben.
 *
 * - Die URL ist zugleich fachliche Identität und Primärschlüssel
 *   eines Artikels. Die Domain-Schnittstelle bleibt dabei unabhängig
 *   von DAO und ArticleRoomDto.
 *
 * Lernziele:
 *
 * - Einen lokalen Repository-Port mit lesenden und schreibenden
 *    Operationen nutzen.
 * - Room-spezifische Typen von Domain und UI fernhalten.
 */
