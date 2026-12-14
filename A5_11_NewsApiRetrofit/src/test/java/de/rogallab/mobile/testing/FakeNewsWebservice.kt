package de.rogallab.mobile.testing

import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto

class FakeNewsWebservice : INewsWebservice {
   data class Request(
      val searchText: String,
      val page: Int,
      val pageSize: Int,
      val sortBy: String,
      val language: String = "de",
   )

   var response = NewsResponseDto()
   var failure: Throwable? = null
   val requests = mutableListOf<Request>()

   override suspend fun getEverything(
      searchText: String,
      page: Int,
      pageSize: Int,
      sortBy: String,
      language: String,
   ): NewsResponseDto {
      failure?.let { throwable -> throw throwable }
      requests += Request(searchText, page, pageSize, sortBy, language)
      return response
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der Fake ersetzt den von Retrofit erzeugten Webservice. Bei einer
 *   erfolgreichen Antwort hält er die für den Aufruf übergebenen Werte fest.
 *
 * Lernziele:
 *
 * - ReadModel-Mapping und Request-Parameter isoliert testen.
 */
