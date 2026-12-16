package de.rogallab.mobile.validation.data.readmodels

import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.testing.FakeNewsWebservice
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class NewsReadModelValidationTest {
   private fun readModel(webservice: FakeNewsWebservice) =
      NewsReadModel(webservice, NetworkExceptionMapper())

   private fun failingReadModel(failure: Throwable) =
      readModel(FakeNewsWebservice().apply { this.failure = failure })

   @Test fun emptyResponse_isSuccessful() = runTest {
      val webservice = FakeNewsWebservice().apply {
         response = NewsResponseDto(status = "ok", totalResults = 0, articles = emptyList())
      }

      val result = readModel(webservice).search("kotlin")

      assertTrue(result.getOrThrow().isEmpty())
      assertEquals(1, webservice.requests.size)
   }

   @Test fun unclassifiedFailure_isReturnedUnchanged() = runTest {
      val failure = IllegalStateException("network failed")

      assertSame(failure, failingReadModel(failure).search("kotlin").exceptionOrNull())
   }

   // The ReadModel passes technical failures to the shared mapper.
   // Shared tests the mapping itself.
   @Test fun technicalFailure_isClassifiedByTheMapper() = runTest {
      val failure = SocketTimeoutException("technical socket detail")

      val result = failingReadModel(failure).search("kotlin").exceptionOrNull()

      assertTrue(result is NetworkTimeoutException)
      assertSame(failure, result?.cause)
   }

   @Test fun cancellation_isThrownUnchanged() = runTest {
      val failure = CancellationException("cancelled")
      try {
         failingReadModel(failure).search("kotlin")
         fail("Cancellation must propagate")
      }
      catch (cancelled: CancellationException) {
         assertSame(failure, cancelled)
      }
   }
}
