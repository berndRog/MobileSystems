package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.remote.ITDriveWebservice
import de.rogallab.mobile.data.remote.dtos.TDriveDto
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.testing.FakeTDriveWebservice
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TDriveRepositoryNetworkContractTest {
   private fun repository(
      readFailure: Throwable? = null,
      writeFailure: Throwable? = null,
      deleteResponse: Response<Unit> = Response.success(Unit),
   ): TDriveRepository {
      val fake = FakeTDriveWebservice().apply {
         drives = listOf(TDriveDto("t1", "p1", "c1",
            Instant.parse("2026-11-01T10:00:00Z"), false))
      }
      val webservice = object : ITDriveWebservice by fake {
         override suspend fun getById(id: String): TDriveDto {
            readFailure?.let { throw it }
            return fake.getById(id)
         }
         override suspend fun create(tDrive: TDriveDto): TDriveDto {
            writeFailure?.let { throw it }
            return fake.create(tDrive)
         }
         override suspend fun update(id: String, tDrive: TDriveDto): TDriveDto {
            writeFailure?.let { throw it }
            return fake.update(id, tDrive)
         }
         override suspend fun delete(id: String): Response<Unit> {
            writeFailure?.let { throw it }
            return deleteResponse
         }
      }
      return TDriveRepository(webservice, NetworkExceptionMapper())
   }

   @Test fun findById_http404_returnsSuccessfulNull() = runTest {
      val failure = HttpException(Response.error<Unit>(404, "missing".toResponseBody()))
      val result = repository(readFailure = failure).findById("t1")
      assertTrue(result.isSuccess)
      assertNull(result.getOrThrow())
   }

   @Test fun findById_httpError_preservesCodeAndCause() = runTest {
      val failure = HttpException(Response.error<Unit>(403, "forbidden".toResponseBody()))
      val mapped = repository(readFailure = failure).findById("t1").exceptionOrNull() as HttpRequestException
      assertEquals(403, mapped.code)
      assertSame(failure, mapped.cause)
   }

   @Test fun findById_classifiedFailure_isNotRewrapped() = runTest {
      val failure = NetworkTimeoutException("technical detail")
      assertSame(failure, repository(readFailure = failure).findById("t1").exceptionOrNull())
   }

   @Test fun findById_serializationFailure_isUnchanged() = runTest {
      val failure = SerializationException("invalid payload")
      assertSame(failure, repository(readFailure = failure).findById("t1").exceptionOrNull())
   }

   @Test fun findById_cancellation_isRethrownUnchanged() = runTest {
      val failure = CancellationException("cancelled")
      try {
         repository(readFailure = failure).findById("t1")
         fail("Cancellation must propagate")
      } catch (actual: CancellationException) {
         assertSame(failure, actual)
      }
   }

   @Test fun failedWrites_preserveObservedStateAndTheFailureContract() = runTest {
      // Den initialen Schreib-Request fehlschlagen lassen, ohne Bild- oder Rollback-Algorithmen zu prüfen.
      val failures = listOf(
         HttpException(Response.error<Unit>(503, "unavailable".toResponseBody())),
         NetworkTimeoutException("technical timeout"),
         SerializationException("invalid payload"),
         CancellationException("cancelled"),
      )
      for (failure in failures) {
         for (operation in listOf("create", "update", "remove")) {
            val repository = repository(writeFailure = failure)
            val observed = mutableListOf<Result<List<TDrive>>>()
            val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
               repository.observeAll().collect { observed += it }
            }
            try {
               val before = observed.toList()
               val entity = observed.last().getOrThrow().single()
               try {
                  val result = when (operation) {
                     "create" -> repository.create(entity.copy(id = "new"))
                     "update" -> repository.update(entity)
                     else -> repository.remove(entity)
                  }
                  assertTrue(result.isFailure)
                  if (failure is CancellationException) fail("Cancellation must not become Result.failure")
                  val actual = result.exceptionOrNull()
                  if (failure is HttpException) {
                     assertEquals(503, (actual as HttpRequestException).code)
                     assertSame(failure, actual.cause)
                  } else assertSame(failure, actual)
               } catch (actual: CancellationException) {
                  assertSame(failure, actual)
               }
               // Kein fehlgeschlagener Schreibvorgang darf Ersetzen, Einfügen oder Löschen veröffentlichen.
               assertEquals(before, observed)
            } finally {
               collector.cancel()
            }
         }
      }
   }

   @Test fun unsuccessfulDeleteResponse_preservesStatusCauseAndObservedState() = runTest {
      val response = Response.error<Unit>(409, "conflict".toResponseBody())
      val repository = repository(deleteResponse = response)
      val observed = mutableListOf<Result<List<TDrive>>>()
      val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
         repository.observeAll().collect { observed += it }
      }
      try {
         val before = observed.toList()
         val actual = repository.remove(observed.last().getOrThrow().single())
            .exceptionOrNull() as HttpRequestException
         assertEquals(409, actual.code)
         assertSame(response, (actual.cause as HttpException).response())
         assertEquals(before, observed)
      } finally {
         collector.cancel()
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Tests sichern den Repository-Vertrag statt die gesamte Mapper-Matrix ab.
 * - HTTP 404 bleibt ein erfolgreiches null-Ergebnis. Andere Fehler erhalten
 *   Status und Ursache; Cancellation bleibt Kontrollfluss.
 * - Fehlgeschlagene Schreiboperationen dürfen den beobachteten Zustand nicht ändern.
 */
