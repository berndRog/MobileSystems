package de.rogallab.mobile.validation.data.repositories

import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.ServerUnreachableException
import de.rogallab.mobile.testing.FakePersonWebservice
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class PersonRepositoryTest {
   private val _web = FakePersonWebservice()

   private fun failingFind(failure: Throwable) = PersonRepository(
      object : IPersonWebservice by _web {
         override suspend fun getById(id: String): PersonDto = throw failure
      },
      NetworkExceptionMapper(),
   )

   @Test fun findById_httpFailureKeepsStatusAndCause() = runTest {
      val failure = HttpException(Response.error<Unit>(403, "forbidden".toResponseBody()))

      val error = failingFind(failure).findById("p1").exceptionOrNull() as HttpRequestException

      assertEquals(403, error.code)
      assertSame(failure, error.cause)
   }

   @Test fun findById_cancellationIsThrownInsteadOfReturned() = runTest {
      val cancelled = CancellationException("cancelled")
      try {
         failingFind(cancelled).findById("p1")
         fail("Cancellation must propagate")
      }
      catch (exception: CancellationException) {
         assertSame(cancelled, exception)
      }
   }

   @Test fun create_networkFailureIsClassified() = runTest {
      val failure = UnknownHostException("controlled host")
      val repository = PersonRepository(
         object : IPersonWebservice by _web {
            override suspend fun create(person: PersonDto): PersonDto = throw failure
         },
         NetworkExceptionMapper(),
      )

      val error = repository.create(Person(id = "p1", firstName = "Ada", lastName = "L"))
         .exceptionOrNull()

      assertTrue(error is ServerUnreachableException)
      assertSame(failure, error!!.cause)
   }

   @Test fun remove_rejectedStatusBecomesAFailureForTheConcreteId() = runTest {
      _web.deleteResponse = Response.error(500, "server error".toResponseBody())
      val repository = PersonRepository(_web, NetworkExceptionMapper())

      val error = repository.remove("p1").exceptionOrNull() as HttpRequestException

      assertEquals(500, error.code)
      assertEquals(listOf("delete:p1"), _web.calls)
   }
}
