package de.rogallab.mobile.data.repositories

import android.app.Application
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.testing.FakePersonWebservice
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonRepositoryDeleteTest {
   private val web = FakePersonWebservice().apply {
      people += FakePersonWebservice.personDto("p1")
   }
   private val repository = PersonRepository(web, NetworkExceptionMapper())

   @Test fun successfulDeleteSendsTheConcreteIdWithoutAnImplicitListGet() = runTest {
      val person = repository.findById("p1").getOrThrow()!!
      assertTrue(repository.remove(person).isSuccess)
      assertEquals(listOf("getById:p1", "delete:p1"), web.calls)
   }

   @Test fun rejectedDeletePreservesHttpStatusAndDoesNotTriggerARead() = runTest {
      web.deleteResponse = Response.error(500, "server error".toResponseBody())
      val person = repository.findById("p1").getOrThrow()!!
      val error = repository.remove(person).exceptionOrNull() as HttpRequestException
      assertEquals(500, error.code)
      assertEquals(listOf("getById:p1", "delete:p1"), web.calls)
   }
}
