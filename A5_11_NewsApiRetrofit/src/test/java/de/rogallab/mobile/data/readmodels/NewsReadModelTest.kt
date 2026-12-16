package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.Globals
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.data.remote.dtos.SourceDto
import de.rogallab.mobile.testing.FakeNewsWebservice
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsReadModelTest {

   @Test
   fun search_normalizesRequestAndMapsValidArticles() = runTest {
      val webservice = FakeNewsWebservice().apply {
         response = NewsResponseDto(
            articles = listOf(
               ArticleRemoteDto(
                  source = SourceDto(name = " Example News "),
                  author = " Ada ",
                  title = " Kotlin News ",
                  description = " Description ",
                  url = " https://example.test/kotlin ",
                  urlToImage = " https://example.test/image.jpg ",
                  publishedAt = " 2026-09-23T10:00:00Z ",
                  content = " Content ",
               ),
               ArticleRemoteDto(title = "Missing URL"),
            )
         )
      }
      val readModel = NewsReadModel(webservice, NetworkExceptionMapper())

      // Der Fake hält den normalisierten Request fest und liefert auch
      // einen Datensatz ohne URL.
      val result = readModel.search("  kotlin  ", page = 2)

      assertTrue(result.isSuccess)
      assertEquals(
         FakeNewsWebservice.Request(
            searchText = "kotlin",
            page = 2,
            pageSize = Globals.pageSize,
            sortBy = "publishedAt",
         ),
         webservice.requests.single(),
      )
      val article = result.getOrThrow().single()
      assertEquals("https://example.test/kotlin", article.url)
      assertEquals("Example News", article.sourceName)
      assertEquals("Ada", article.author)
      assertEquals("Kotlin News", article.title)
      assertEquals("https://example.test/image.jpg", article.imageUrl)
   }

   @Test
   fun search_duplicateUrl_appearsOnce() = runTest {
      val webservice = FakeNewsWebservice().apply {
         response = NewsResponseDto(
            articles = listOf(
               ArticleRemoteDto(url = "https://example.test/same", title = "First"),
               ArticleRemoteDto(url = "https://example.test/same", title = "Second"),
               ArticleRemoteDto(url = "https://example.test/other", title = "Other"),
            )
         )
      }
      val readModel = NewsReadModel(webservice, NetworkExceptionMapper())

      val articles = readModel.search("kotlin").getOrThrow()

      assertEquals(
         listOf("https://example.test/same", "https://example.test/other"),
         articles.map { it.url },
      )
      assertEquals("First", articles.first().title)
   }

   @Test
   fun search_apiStatusError_returnsFailure() = runTest {
      val webservice = FakeNewsWebservice().apply {
         response = NewsResponseDto(status = "error")
      }
      val readModel = NewsReadModel(webservice, NetworkExceptionMapper())

      val result = readModel.search("kotlin")

      assertTrue(result.isFailure)
      assertTrue(result.exceptionOrNull() is IllegalStateException)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Tests prüfen Request-Normalisierung, Seitenparameter, Mapping,
 *     doppelte URLs und den API-Status ohne echten Netzwerkzugriff.
 *
 * Lernziele:
 *
 * - Eine ReadModel-Grenze mit einem Webservice-Fake isoliert testen.
 * - Erfolgs- und Fehlerpfad eines entfernten Lesezugriffs absichern.
 */
