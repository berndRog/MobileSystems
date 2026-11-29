package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.testing.FakePersonWebservice
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class PersonRepositoryNetworkContractTest {
   private fun repository(failure: Throwable): PersonRepository {
      val webservice = object : IPersonWebservice by FakePersonWebservice() {
         override suspend fun getById(id: String): PersonDto = throw failure
      }
      return PersonRepository(webservice, NetworkExceptionMapper())
   }

   @Test fun findById_http404_remainsSuccessfulNull() = runTest {
      val failure = HttpException(Response.error<Unit>(404, "missing".toResponseBody()))
      val result = repository(failure).findById("missing")
      assertTrue(result.isSuccess)
      assertNull(result.getOrThrow())
   }

   @Test fun findById_otherHttpFailures_preserveCodeAndCause() = runTest {
      val failure = HttpException(Response.error<Unit>(403, "forbidden".toResponseBody()))
      val mapped = repository(failure).findById("p1").exceptionOrNull() as HttpRequestException
      assertEquals(403, mapped.code)
      assertSame(failure, mapped.cause)
   }

   @Test fun findById_classifiedFailure_remainsTheSameInstance() = runTest {
      val failure = NetworkTimeoutException("technical detail")
      assertSame(failure, repository(failure).findById("p1").exceptionOrNull())
   }

   @Test fun findById_serializationFailure_remainsTheSameInstance() = runTest {
      val failure = kotlinx.serialization.SerializationException("invalid JSON")
      assertSame(failure, repository(failure).findById("p1").exceptionOrNull())
   }

   @Test fun findById_cancellation_isThrownInsteadOfReturned() = runTest {
      val failure = CancellationException("cancelled")
      try {
         repository(failure).findById("p1")
         throw AssertionError("Cancellation must propagate")
      } catch (actual: CancellationException) {
         assertSame(failure, actual)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der technische Mapper verändert den fachlichen Repository-Vertrag nicht:
 *   HTTP 404 beim Einzelabruf bleibt ein erfolgreiches null-Ergebnis.
 * - Andere HTTP-Fehler erhalten Status und Ursache; klassifizierte Fehler
 *   bleiben identisch und Cancellation wird nicht als Result.failure geliefert.
 */
