package de.rogallab.mobile.validation.data.readmodels

import de.rogallab.mobile.data.mapping.toPerson
import de.rogallab.mobile.data.mapping.toPersonListItem
import de.rogallab.mobile.data.readmodels.PersonReadModel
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

class PersonReadModelTest {
   private val web = FakePersonWebservice()
   private val model = PersonReadModel(web, NetworkExceptionMapper())

   @Test fun oneReadUsesOneGetAndKeepsTheServerOrder() = runTest {
      val zulu = FakePersonWebservice.personDto("z").copy(lastName = "Zulu")
      val alpha = FakePersonWebservice.personDto("a").copy(lastName = "alpha")
      web.people = mutableListOf(zulu, alpha)

      val items = model.selectListItems().getOrThrow()

      // Only the server sorts. The app keeps its order.
      assertEquals(listOf(zulu.toPerson().toPersonListItem(), alpha.toPerson().toPersonListItem()), items)
      assertEquals(listOf("getAll"), web.calls)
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

   @Test fun cancellationPropagatesUnchanged() = runTest {
      val cause = CancellationException("cancelled")
      web.getAllFailure = cause
      try {
         model.selectListItems()
         fail("Cancellation must propagate")
      }
      catch (cancelled: CancellationException) {
         assertSame(cause, cancelled)
      }
   }
}
