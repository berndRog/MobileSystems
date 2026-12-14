package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.ServerUnreachableException
import de.rogallab.mobile.testing.FakePersonWebservice
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class PersonReadModelTest {
   private val web = FakePersonWebservice()
   private val model = PersonReadModel(web, NetworkExceptionMapper())

   @Test fun oneReadUsesOneGetAndMapsDtoDirectly() = runTest {
      val dto = FakePersonWebservice.personDto(imageUrl = FakePersonWebservice.IMAGE_URL)
         .copy(firstName = "Anna Lena", email = "anna@example.org", phone = "123")
      web.people += dto
      assertEquals(listOf(dto.toPersonListItem()), model.selectListItems().getOrThrow())
      assertEquals(listOf("getAll"), web.calls)
      assertEquals("Anna Lena Lovelace", model.selectListItems().getOrThrow().single().fullName)
   }

   @Test fun emptyResponseIsSuccessful() = runTest {
      assertEquals(emptyList<Any>(), model.selectListItems().getOrThrow())
      assertEquals(listOf("getAll"), web.calls)
   }

   @Test fun eachReadReturnsCurrentResponseWithoutRetainingAList_andKeepsCaseInsensitiveListOrder() = runTest {
      val first = FakePersonWebservice.personDto("z").copy(lastName = "alpha")
      val second = FakePersonWebservice.personDto("a").copy(lastName = "Zulu")
      web.people = mutableListOf(second, first)
      assertEquals(listOf("z", "a"), model.selectListItems().getOrThrow().map { it.id })
      // Die zweite Serverantwort enthält weniger Daten.
      // Das ReadModel liest erneut.
      web.people = mutableListOf(second)
      assertEquals(listOf("a"), model.selectListItems().getOrThrow().map { it.id })
      assertEquals(2, web.calls.count { it == "getAll" })
   }

   @Test fun networkFailureIsClassifiedAndKeepsCause() = runTest {
      val cause = UnknownHostException("controlled host")
      web.getAllFailure = cause
      val error = model.selectListItems().exceptionOrNull()
      assertTrue(error is ServerUnreachableException)
      assertSame(cause, error!!.cause)
   }

   @Test fun httpFailureKeepsStatusAndCause() = runTest {
      val cause = HttpException(Response.error<Unit>(503, "offline".toResponseBody()))
      web.getAllFailure = cause
      val error = model.selectListItems().exceptionOrNull() as HttpRequestException
      assertEquals(503, error.code)
      assertSame(cause, error.cause)
   }

   @Test fun classifiedFailureIsNotWrappedAgain() = runTest {
      val cause = ServerUnreachableException("controlled")
      web.getAllFailure = cause
      assertSame(cause, model.selectListItems().exceptionOrNull())
   }

   @Test fun cancellationPropagatesUnchanged_andNextReadCanRetry() = runTest {
      val cause = CancellationException("cancelled")
      web.getAllFailure = cause
      try {
         model.selectListItems()
         fail("Cancellation must propagate")
      }
      catch (cancelled: CancellationException) {
         assertSame(cause, cancelled)
      }
      web.getAllFailure = null
      assertTrue(model.selectListItems().isSuccess)
   }
}
