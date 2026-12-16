package de.rogallab.mobile.data.readmodels

import androidx.paging.PagingSource
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.testing.FakeNewsWebservice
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
}
