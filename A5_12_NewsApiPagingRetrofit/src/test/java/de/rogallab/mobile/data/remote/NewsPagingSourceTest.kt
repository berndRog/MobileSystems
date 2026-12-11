package de.rogallab.mobile.data.remote

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.testing.asSnapshot
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.readmodels.NewsPagingSource
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.testing.FakeNewsWebservice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.net.SocketTimeoutException

class NewsPagingSourceTest {
   private fun source(web: INewsWebservice) = NewsPagingSource(web, "  kotlin  ", NetworkExceptionMapper())
   private fun refresh(key: Int? = null, size: Int = 150) =
      PagingSource.LoadParams.Refresh<Int>(key, size, false)
   private fun response(count: Int, total: Int) = NewsResponseDto(
      status = "ok", totalResults = total,
      articles = List(count) { ArticleRemoteDto(url = "https://example.test/$it", title = "News $it") },
   )

   @Test fun initialLoad_usesFixedPageSizeDespiteLargerLoadHint() = runTest {
      val web = FakeNewsWebservice().apply { response = response(Globals.pageSize, Globals.maxResults + 20) }
      val page = source(web).load(refresh()) as PagingSource.LoadResult.Page
      assertEquals(FakeNewsWebservice.Request("kotlin", 1, Globals.pageSize, "publishedAt", "de"), web.requests.single())
      assertEquals(Globals.pageSize, page.data.size)
      assertNull(page.prevKey)
      assertEquals(2, page.nextKey)
   }

   @Test fun append_usesNextPageAndStopsAtTotal() = runTest {
      val lastPage = (Globals.maxResults + Globals.pageSize - 1) / Globals.pageSize
      val web = FakeNewsWebservice().apply { response = response(Globals.pageSize, Globals.maxResults + 20) }
      val page = source(web).load(PagingSource.LoadParams.Append(lastPage, Globals.pageSize, false)) as PagingSource.LoadResult.Page
      assertEquals(FakeNewsWebservice.Request("kotlin", lastPage, Globals.pageSize, "publishedAt", "de"),
         web.requests.single())
      assertEquals(lastPage - 1, page.prevKey)
      assertNull(page.nextKey)
   }

   @Test fun filteringInvalidRecords_doesNotStopPagination() = runTest {
      val web = FakeNewsWebservice().apply {
         response = NewsResponseDto(status = "ok", totalResults = 100,
            articles = List(Globals.pageSize) { ArticleRemoteDto(url = null) })
      }
      val page = source(web).load(refresh()) as PagingSource.LoadResult.Page
      assertTrue(page.data.isEmpty())
      assertEquals(2, page.nextKey)
   }

   @Test fun emptyResponse_stopsEvenWhenTotalIsStale() = runTest {
      val web = FakeNewsWebservice().apply { response = response(0, 1000) }
      val page = source(web).load(refresh()) as PagingSource.LoadResult.Page
      assertNull(page.nextKey)
   }

   @Test fun networkFailure_preservesCause_andSamePageCanBeRetried() = runTest {
      val original = SocketTimeoutException("controlled timeout")
      val web = FakeNewsWebservice().apply { failure = original }
      val source = source(web)
      val params = PagingSource.LoadParams.Append(2, Globals.pageSize, false)
      val error = source.load(params) as PagingSource.LoadResult.Error
      assertTrue(error.throwable is NetworkTimeoutException)
      assertSame(original, error.throwable.cause)
      web.failure = null
      web.response = response(5, Globals.pageSize + 5)
      val page = source.load(params) as PagingSource.LoadResult.Page
      assertEquals(5, page.data.size)
      assertEquals(List(2) {
         FakeNewsWebservice.Request("kotlin", 2, Globals.pageSize, "publishedAt", "de")
      }, web.requests)
      assertNull(page.nextKey)
   }

   @Test fun apiError_isNotAnEmptySuccess() = runTest {
      val web = FakeNewsWebservice().apply { response = NewsResponseDto(status = "error") }
      val error = source(web).load(refresh()) as PagingSource.LoadResult.Error
      assertTrue(error.throwable is IllegalStateException)
   }

   @Test fun cancellation_propagatesUnchanged() = runTest {
      val cancelled = CancellationException("cancelled")
      val web = FakeNewsWebservice().apply { failure = cancelled }
      try {
         source(web).load(refresh())
         fail("Cancellation must propagate")
      } catch (actual: CancellationException) { assertSame(cancelled, actual) }
   }

   @Test fun refreshKey_usesAnchorPage() {
      val page = PagingSource.LoadResult.Page<Int, Article>(
         listOf(Article(url = "https://example.test/a")), 1, 3,
      )
      val state = PagingState(listOf(page), 0, PagingConfig(50), 0)
      assertEquals(2, source(FakeNewsWebservice()).getRefreshKey(state))
      assertNull(source(FakeNewsWebservice()).getRefreshKey(
         PagingState(emptyList(), null, PagingConfig(50), 0)))
   }

   @Test fun pager_refreshStartsANewSourceForTheSameQuery() = runTest {
      val web = FakeNewsWebservice().apply { response = response(3, 3) }
      val items = NewsReadModel(web, NetworkExceptionMapper()).searchPaged("kotlin").asSnapshot {
         refresh()
      }
      assertEquals(3, items.size)
      assertEquals(listOf(1, 1), web.requests.map { it.page })
      assertTrue(web.requests.all {
         it.searchText == "kotlin" && it.pageSize == Globals.pageSize &&
            it.language == "de" && it.sortBy == "publishedAt"
      })
   }

   @Test fun pager_scrollLoadsPagesInOrder_andStopsAtTheConfiguredResultLimit() = runTest {
      val requests = mutableListOf<FakeNewsWebservice.Request>()
      val web = object : INewsWebservice {
         override suspend fun getEverything(searchText: String, page: Int, pageSize: Int, sortBy: String, language: String): NewsResponseDto {
            requests += FakeNewsWebservice.Request(searchText, page, pageSize, sortBy, language)
            val start = (page - 1) * pageSize
            return NewsResponseDto(status = "ok", totalResults = 105,
               articles = (start until minOf(start + pageSize, 105)).map {
                  ArticleRemoteDto(url = "https://example.test/$it", title = "News $it")
               })
         }
      }
      val items = NewsReadModel(web, NetworkExceptionMapper()).searchPaged("kotlin").asSnapshot {
         appendScrollWhile { true }
      }
      val expectedCount = minOf(105, Globals.maxResults)
      val lastPage = (expectedCount + Globals.pageSize - 1) / Globals.pageSize
      assertEquals(expectedCount, items.size)
      assertEquals(expectedCount, items.map { it.url }.distinct().size)
      assertEquals((1..lastPage).toList(), requests.map { it.page })
      assertTrue(requests.all {
         it.searchText == "kotlin" && it.pageSize == Globals.pageSize &&
            it.language == "de" && it.sortBy == "publishedAt"
      })
   }
}
