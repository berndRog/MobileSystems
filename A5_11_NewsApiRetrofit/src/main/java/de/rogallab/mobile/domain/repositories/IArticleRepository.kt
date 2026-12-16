package de.rogallab.mobile.domain.repositories

import de.rogallab.mobile.domain.entities.Article
import kotlinx.coroutines.flow.Flow

// Erwartbare Fehler liefert das Repository als Result.failure. Eine
// CancellationException wirft es weiter.
interface IArticleRepository {
   fun observeAll(): Flow<Result<List<Article>>>

   // Ein bereits gespeicherter Artikel wird ersetzt.
   suspend fun save(article: Article): Result<Unit>

   suspend fun remove(url: String): Result<Unit>
}
