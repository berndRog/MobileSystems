package de.rogallab.mobile.data.readmodels

import androidx.paging.PagingSource
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.shared.data.network.*
import de.rogallab.mobile.testing.FakeNewsWebservice
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class NewsPagingSourceNetworkContractTest {
   private fun source(failure: Throwable) =
      NewsPagingSource(FakeNewsWebservice().apply { this.failure = failure }, "kotlin", NetworkExceptionMapper())

   private fun refresh() = PagingSource.LoadParams.Refresh<Int>(null, Globals.pageSize, false)

   @Test fun classifiedFailures_preserveIdentity() = runTest {
      listOf(NoInternetConnectionException(), NetworkTimeoutException("technical")).forEach {
         assertSame(it, (source(it).load(refresh()) as PagingSource.LoadResult.Error).throwable)
      }
   }

   @Test fun timeout_preservesOriginalCause() = runTest {
      val failure = SocketTimeoutException("technical socket detail")
      val result = (source(failure).load(refresh()) as PagingSource.LoadResult.Error).throwable
      assertTrue(result is NetworkTimeoutException)
      assertSame(failure, result.cause)
   }

   @Test fun relevantHttpStatuses_preserveCodeAndCause() = runTest {
      for (code in listOf(400, 401, 403, 429, 500, 503, 599)) {
         val failure = HttpException(Response.error<Unit>(code, """{"status":"error","code":"fixture","message":"technical"}""".toResponseBody()))
         val mapped = (source(failure).load(refresh()) as PagingSource.LoadResult.Error).throwable as HttpRequestException
         assertEquals(code, mapped.code)
         assertSame(failure, mapped.cause)
      }
   }

   @Test fun serializationFailure_isNotReclassified() = runTest {
      val failure = SerializationException("invalid JSON")
      assertSame(failure, (source(failure).load(refresh()) as PagingSource.LoadResult.Error).throwable)
   }

   @Test fun cancellation_isThrownUnchanged() = runTest {
      val failure = CancellationException("cancelled")
      try {
         source(failure).load(refresh())
         fail("Cancellation must propagate")
      } catch (actual: CancellationException) {
         assertSame(failure, actual)
      }
   }

   @Test fun apiErrorInSuccessfulHttpResponse_isNotAnEmptySuccessfulSearch() = runTest {
      val web = FakeNewsWebservice().apply {
         response = NewsResponseDto(status = "error", code = "rateLimited", message = "remote detail")
      }
      val result = NewsPagingSource(web, "kotlin", NetworkExceptionMapper()).load(refresh())
      assertTrue(result is PagingSource.LoadResult.Error)
      val failure = (result as PagingSource.LoadResult.Error).throwable
      assertTrue(failure is IllegalStateException)
      assertFalse(failure is NetworkException)
      assertFalse(failure.message.orEmpty().contains("remote detail"))
   }
}
