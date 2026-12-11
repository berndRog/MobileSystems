package de.rogallab.mobile.data.readmodels

import androidx.paging.PagingSource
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

class NewsPagingSourceMappingTest {

   @Test
   fun load_normalizesRequestAndMapsValidArticles() = runTest {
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
      val source = NewsPagingSource(webservice, "  kotlin  ", NetworkExceptionMapper())

      val result = source.load(PagingSource.LoadParams.Refresh(2, 150, false))

      assertTrue(result is PagingSource.LoadResult.Page)
      assertEquals(
         FakeNewsWebservice.Request(
            searchText = "kotlin",
            page = 2,
            pageSize = Globals.pageSize,
            sortBy = "publishedAt",
         ),
         webservice.requests.single(),
      )
      val article = (result as PagingSource.LoadResult.Page).data.single()
      assertEquals("https://example.test/kotlin", article.url)
      assertEquals("Example News", article.sourceName)
      assertEquals("Ada", article.author)
      assertEquals("Kotlin News", article.title)
      assertEquals("https://example.test/image.jpg", article.imageUrl)
   }

   @Test
   fun load_emptyResponse_isSuccessful() = runTest {
      val webservice = FakeNewsWebservice().apply {
         response = NewsResponseDto(status = "ok", totalResults = 0, articles = emptyList())
      }
      val source = NewsPagingSource(webservice, "  kotlin  ", NetworkExceptionMapper())
      val result = source.load(PagingSource.LoadParams.Refresh(null, Globals.pageSize, false))
      assertTrue(result is PagingSource.LoadResult.Page)
      assertTrue((result as PagingSource.LoadResult.Page).data.isEmpty())
      assertEquals(1, webservice.requests.size)
   }

   @Test
   fun load_webserviceFailure_returnsFailure() = runTest {
      val failure = IllegalStateException("network failed")
      val source = NewsPagingSource(
         FakeNewsWebservice().apply { this.failure = failure },
         "kotlin",
         NetworkExceptionMapper(),
      )

      val result = source.load(PagingSource.LoadParams.Refresh(null, Globals.pageSize, false))

      assertTrue(result is PagingSource.LoadResult.Error)
      assertEquals(failure, (result as PagingSource.LoadResult.Error).throwable)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Tests prüfen Request-Normalisierung, Paging-Parameter, Mapping und das
 *   Filtern ungültiger API-Datensätze ohne echten Netzwerkzugriff.
 *
 * Lernziele:
 *
 * - Die PagingSource mit einem Webservice-Fake isoliert testen.
 * - Erfolgs- und Fehlerpfad eines entfernten Lesezugriffs absichern.
 */
