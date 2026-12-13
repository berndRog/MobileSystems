package de.rogallab.mobile.domain

import de.rogallab.mobile.domain.entities.Article
import kotlinx.coroutines.flow.Flow

interface IArticleRepository {
   // Beobachtet alle in der lokalen Room-Datenbank gespeicherten Artikel.
   fun observeAll(): Flow<Result<List<Article>>>

   // Fügt einen lokal gespeicherten Artikel ein oder ersetzt ihn.
   suspend fun save(article: Article): Result<Unit>

   // Entfernt den lokal gespeicherten, durch seine URL identifizierten Artikel.
   suspend fun remove(url: String): Result<Unit>
}

/*
 * Didaktik und Lernziele
 *
 * - Gespeicherte Artikel liegen lokal in Room und sind deshalb als Flow
 *   beobachtbar. Änderungen werden automatisch an die UI weitergegeben.
 *
 * - Die URL ist zugleich fachliche Identität und Primärschlüssel eines Artikels.
 *   Die Domain-Schnittstelle bleibt dabei unabhängig von DAO und ArticleRoomDto.
 *
 * Lernziele:
 *
 * - Einen lokalen Repository-Port mit lesenden und schreibenden Operationen nutzen.
 * - Room-spezifische Typen von Domain und UI fernhalten.
 */
