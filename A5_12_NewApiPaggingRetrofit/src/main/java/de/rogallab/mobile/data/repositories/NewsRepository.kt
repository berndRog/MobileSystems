package de.rogallab.mobile.data.repositories

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.remote.NewsPagingSource
import kotlinx.coroutines.flow.Flow
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.data.mapping.toDomainOrNull
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.domain.INewsRepository
import de.rogallab.mobile.domain.entities.Article
import kotlinx.coroutines.CancellationException

class NewsRepository(
   private val _newsWebservice: INewsWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : INewsRepository {
   override fun searchPaged(searchText: String): Flow<PagingData<Article>> =
      Pager(
         config = PagingConfig(
            pageSize = Globals.pageSize,
            initialLoadSize = Globals.pageSize,
            prefetchDistance = 5,
            enablePlaceholders = false,
         ),
         pagingSourceFactory = {
            NewsPagingSource(
               _newsWebservice, searchText.trim(), _networkExceptionMapper,
            )
         },
      ).flow

   override suspend fun search(
      searchText: String,
      page: Int,
   ): Result<List<Article>> =
      try {
         // The repository owns request normalization and the configured page size.
         val response = _newsWebservice.getEverything(
            searchText = searchText.trim(),
            page = page,
            pageSize = Globals.pageSize,
         )

         // HTTP errors are raised by Retrofit before DTO conversion. An API error
         // inside a successful HTTP response is not a successful empty search.
         // Do not log or display the remote message, which may contain request details.
         check(response.status != "error") { "NewsAPI returned status=error" }

         Result.success(
            // Invalid remote records are ignored at the mapping boundary.
            response.articles.mapNotNull { articleDto ->
               articleDto.toDomainOrNull()
            }
         )
      } catch (exception: CancellationException) {
         throw exception
      } catch (throwable: Throwable) {
         Result.failure(_networkExceptionMapper.map(throwable))
      }
}

/*
 * Didaktik und Lernziele
 *
 * - NewsRepository übersetzt den anwendungsinternen Suchauftrag in einen
 *   Retrofit-Aufruf und bildet anschließend Remote-DTOs auf Domain-Artikel ab.
 *
 * - Unvollständige API-Datensätze ohne URL werden an der Mapping-Grenze
 *   verworfen. Die UI erhält dadurch nur verwendbare Domain-Objekte.
 *
 * - Shared klassifiziert technische Netzwerkfehler und erhält HTTP-Status und
 *   Ursache. Serialisierungsfehler bleiben unverändert und verwenden in der UI
 *   den fachlichen Fallback. HTTP-Fehlertexte werden nicht aus dem Serverbody angezeigt.
 * - CancellationException wird erneut geworfen, damit strukturierte Coroutine-
 *   Cancellation nicht fälschlich als normaler Ladefehler behandelt wird.
 *
 * Lernziele:
 *
 * - Request-Normalisierung und Mapping in der Data-Schicht bündeln.
 * - Fehler als Result liefern, Cancellation jedoch unverändert weitergeben.
 */
