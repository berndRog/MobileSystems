package de.rogallab.mobile.testing

import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article

class FakeNewsReadModel : INewsReadModel {
   data class SearchRequest(val searchText: String, val page: Int)

   var searchResult: Result<List<Article>> = Result.success(emptyList())
   val searchRequests = mutableListOf<SearchRequest>()

   override suspend fun search(
      searchText: String,
      page: Int,
   ): Result<List<Article>> {
      // Records the call and returns the configured result.
      searchRequests += SearchRequest(searchText, page)
      return searchResult
   }
}
