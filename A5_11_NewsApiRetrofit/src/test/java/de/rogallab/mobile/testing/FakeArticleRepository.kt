package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.repositories.IArticleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class FakeArticleRepository(
   articles: List<Article> = emptyList(),
) : IArticleRepository {
   val articlesFlow = MutableStateFlow(articles)

   // Like the Room repository, a failed observation emits one failure
   // and then completes.
   var observeFailure: Throwable? = null
   var saveResult: Result<Unit> = Result.success(Unit)
   var removeResult: Result<Unit> = Result.success(Unit)

   val saved = mutableListOf<Article>()
   val removedUrls = mutableListOf<String>()

   override fun observeAll(): Flow<Result<List<Article>>> = flow {
      observeFailure?.let { throwable ->
         emit(Result.failure(throwable))
         return@flow
      }
      emitAll(articlesFlow.map { articles -> Result.success(articles) })
   }

   override suspend fun save(article: Article): Result<Unit> {
      if (saveResult.isSuccess) {
         saved += article
         articlesFlow.value = articlesFlow.value.filterNot { it.url == article.url } + article
      }
      return saveResult
   }

   override suspend fun remove(url: String): Result<Unit> {
      if (removeResult.isSuccess) {
         removedUrls += url
         articlesFlow.value = articlesFlow.value.filterNot { it.url == url }
      }
      return removeResult
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der Fake bildet das beobachtbare Verhalten des Room-Repositorys im Speicher
 *   nach. Erfolgreiche Schreibzugriffe erzeugen einen neuen Flow-Zustand.
 *
 * Lernziele:
 *
 * - Reaktive Repository-Abhängigkeiten ohne Datenbank testen.
 * - Erfolgs- und Fehlerpfade gezielt konfigurieren.
 */
