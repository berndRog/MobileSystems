package de.rogallab.mobile.data.readmodels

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

class NewsReadModelNetworkContractTest {
   private fun readModel(failure: Throwable) =
      NewsReadModel(FakeNewsWebservice().apply { this.failure = failure }, NetworkExceptionMapper())

   @Test fun classifiedFailures_preserveIdentity() = runTest {
      listOf(NoInternetConnectionException(), NetworkTimeoutException("technical")).forEach {
         assertSame(it, readModel(it).search("kotlin").exceptionOrNull())
      }
   }

   @Test fun timeout_preservesOriginalCause() = runTest {
      val failure = SocketTimeoutException("technical socket detail")
      val result = readModel(failure).search("kotlin").exceptionOrNull()
      assertTrue(result is NetworkTimeoutException)
      assertSame(failure, result?.cause)
   }

   @Test fun relevantHttpStatuses_preserveCodeAndCause() = runTest {
      for (code in listOf(400, 401, 403, 429, 500, 503, 599)) {
         val failure = HttpException(Response.error<Unit>(code, """{"status":"error","code":"fixture","message":"technical"}""".toResponseBody()))
         val mapped = readModel(failure).search("kotlin").exceptionOrNull() as HttpRequestException
         assertEquals(code, mapped.code)
         assertSame(failure, mapped.cause)
      }
   }

   @Test fun serializationFailure_isNotReclassified() = runTest {
      val failure = SerializationException("invalid JSON")
      assertSame(failure, readModel(failure).search("kotlin").exceptionOrNull())
   }

   @Test fun cancellation_isThrownUnchanged() = runTest {
      val failure = CancellationException("cancelled")
      try {
         readModel(failure).search("kotlin")
         fail("Cancellation must propagate")
      }
      catch (cancelled: CancellationException) {
         assertSame(failure, cancelled)
      }
   }

//   @Test fun apiErrorInSuccessfulHttpResponse_isNotAnEmptySuccessfulSearch() = runTest {
//      val web = FakeNewsWebservice().apply {
//         response = NewsResponseDto(status = "error", code = "rateLimited", message = "remote detail")
//      }
//      val result = NewsReadModel(web, NetworkExceptionMapper()).search("kotlin")
//      assertTrue(result.isFailure)
//      assertTrue(result.exceptionOrNull() is IllegalStateException)
//      assertFalse(result.exceptionOrNull() is NetworkException)
//      assertFalse(result.exceptionOrNull()?.message.orEmpty().contains("remote detail"))
//   }
}
