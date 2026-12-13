package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.INewsReadModel
import de.rogallab.mobile.domain.entities.Article

class FakeNewsReadModel : INewsReadModel {
   data class SearchRequest(val searchText: String, val page: Int)

   var searchResult: Result<List<Article>> = Result.success(emptyList())
   val searchRequests = mutableListOf<SearchRequest>()

   override fun searchPaged(searchText: String): kotlinx.coroutines.flow.Flow<androidx.paging.PagingData<Article>> =
      androidx.paging.Pager(
         androidx.paging.PagingConfig(pageSize = 50, initialLoadSize = 50, enablePlaceholders = false),
      ) {
         object : androidx.paging.PagingSource<Int, Article>() {
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Article> =
               try {
                  // Jeden Paging-Ladevorgang vor Rückgabe des konfigurierten Ergebnisses erfassen.
                  searchRequests += SearchRequest(searchText, params.key ?: 1)
                  LoadResult.Page(searchResult.getOrThrow(), null, null)
               } catch (e: kotlinx.coroutines.CancellationException) { throw e }
               catch (e: Exception) { LoadResult.Error(e) }
            override fun getRefreshKey(state: androidx.paging.PagingState<Int, Article>): Int? = null
         }
      }.flow

}

/*
 * Didaktik und Lernziele
 *
 * - Der Fake macht Suchparameter und Result kontrollierbar, ohne einen echten
 *   HTTP-Aufruf auszuführen.
 *
 * Lernziele:
 *
 * - ViewModel-Verhalten mit einem ReadModel-Fake getrennt von Retrofit testen.
 * - Aufrufe einer Abhängigkeit über aufgezeichnete Parameter verifizieren.
 */
