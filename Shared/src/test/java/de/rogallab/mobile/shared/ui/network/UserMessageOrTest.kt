package de.rogallab.mobile.shared.ui.network

import de.rogallab.mobile.shared.R
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkRequestException
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.shared.data.network.NoInternetConnectionException
import de.rogallab.mobile.shared.data.network.NoLocalNetworkException
import de.rogallab.mobile.shared.data.network.NoNetworkConnectionException
import de.rogallab.mobile.shared.data.network.ServerUnreachableException
import de.rogallab.mobile.shared.domain.IStringProvider
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class UserMessageOrTest {
   private class RecordingStrings : IStringProvider {
      val calls = mutableListOf<Pair<Int, List<Any>>>()
      override fun getString(resId: Int, vararg args: Any): String {
         calls += resId to args.toList()
         return "localized message"
      }
   }

   @Test fun allSevenTypes_resolveResourcesInsteadOfTechnicalMessages() {
      val cases = listOf(
         NoNetworkConnectionException("technical") to R.string.error_no_network_connection,
         NoLocalNetworkException("technical") to R.string.error_no_local_network_connection,
         NoInternetConnectionException("technical") to R.string.error_no_internet_connection,
         NetworkTimeoutException("technical") to R.string.error_network_timeout,
         ServerUnreachableException("technical") to R.string.error_server_unreachable,
         HttpRequestException(401, "technical") to R.string.error_http_unauthorized,
         NetworkRequestException("technical") to R.string.error_network_request,
      )
      cases.forEach { (failure, resource) ->
         val strings = RecordingStrings()
         assertEquals("localized message", failure.userMessageOr("fallback", strings))
         assertEquals(listOf(resource to emptyList<Any>()), strings.calls)
         assertEquals("technical", failure.message)
      }
   }

   @Test fun httpStatuses_areDifferentiated_andGenericHttpIncludesTheCode() {
      val cases = listOf(
         400 to R.string.error_http_bad_request,
         401 to R.string.error_http_unauthorized,
         403 to R.string.error_http_forbidden,
         404 to R.string.error_http_not_found,
         409 to R.string.error_http_conflict,
         429 to R.string.error_http_too_many_requests,
         500 to R.string.error_http_server,
         503 to R.string.error_http_server,
         599 to R.string.error_http_server,
         499 to R.string.error_http_request,
         600 to R.string.error_http_request,
         418 to R.string.error_http_request,
      )
      cases.forEach { (code, resource) ->
         val strings = RecordingStrings()
         HttpRequestException(code, "technical HTTP detail").userMessageOr("fallback", strings)
         val args = if (resource == R.string.error_http_request) listOf(code) else emptyList()
         assertEquals(listOf(resource to args), strings.calls)
      }
   }

   @Test fun blankTechnicalMessage_stillUsesTheClassifiedResource() {
      val strings = RecordingStrings()
      assertEquals("localized message", NetworkTimeoutException("").userMessageOr("fallback", strings))
      assertEquals(listOf(R.string.error_network_timeout to emptyList<Any>()), strings.calls)
   }

   @Test fun unclassifiedFailures_keepFeatureFallbackWithoutResourceAccess() {
      val strings = RecordingStrings()
      listOf(SerializationException("JSON detail"), IllegalStateException("domain detail")).forEach {
         assertEquals("feature fallback", it.userMessageOr("feature fallback", strings))
      }
      assertEquals(emptyList<Pair<Int, List<Any>>>(), strings.calls)
   }

   @Test fun cancellation_isRethrownBeforeResourceAccess() {
      val strings = RecordingStrings()
      val failure = CancellationException("cancelled")
      assertSame(failure, assertThrows(CancellationException::class.java) {
         failure.userMessageOr("fallback", strings)
      })
      assertEquals(emptyList<Pair<Int, List<Any>>>(), strings.calls)
   }
}
