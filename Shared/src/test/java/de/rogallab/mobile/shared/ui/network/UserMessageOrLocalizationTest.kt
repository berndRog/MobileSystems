package de.rogallab.mobile.shared.ui.network

import android.app.Application
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.NoNetworkConnectionException
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class UserMessageOrLocalizationTest {
   private val _technical = "private backend diagnostic at internal.example"

   private fun strings(languageTag: String): StringProvider {
      val application = ApplicationProvider.getApplicationContext<Application>()
      val configuration = Configuration(application.resources.configuration).apply {
         setLocale(Locale.forLanguageTag(languageTag))
      }
      return StringProvider(application.createConfigurationContext(configuration))
   }

   @Test fun genericHttpStatuses_formatTheCodeThroughTheRealStringProvider() {
      for (code in listOf(418, 499, 600)) {
         val failure = HttpRequestException(code, _technical)
         assertEquals("HTTP error ($code)", failure.userMessageOr("fallback", strings("en-US")))
         assertEquals("HTTP-Fehler ($code)", failure.userMessageOr("fallback", strings("de-DE")))
      }
   }

   @Test fun localization_preservesMappedTechnicalDetailsAndOriginalCauses() {
      val mapper = NetworkExceptionMapper()
      val http = HttpException(Response.error<Unit>(418, _technical.toResponseBody()))
      val causes = listOf(
         SocketTimeoutException(_technical),
         UnknownHostException(_technical),
         IOException(_technical),
         http,
      )
      val expectedTechnicalMessages = listOf(
         "Network timeout", "Server unreachable", "Network request failed", "HTTP 418",
      )
      causes.zip(expectedTechnicalMessages).forEach { (cause, expectedTechnicalMessage) ->
         val classified = mapper.map(cause)
         for (locale in listOf("en-US", "de-DE")) {
            val message = classified.userMessageOr("fallback", strings(locale))
            assertFalse(message.contains(_technical))
            assertSame(classified, mapper.map(classified))
            assertSame(cause, classified.cause)
            assertEquals(expectedTechnicalMessage, classified.message)
         }
         if (classified is HttpRequestException) assertEquals(418, classified.code)
      }
   }

   @Test fun unsupportedLocale_fallsBackToDefaultEnglishResources() {
      assertEquals("No network connection",
         NoNetworkConnectionException(_technical).userMessageOr("fallback", strings("fr-FR")))
   }
}

/*
 * Test notes
 *
 * The tests add real Android texts to the plain check of resource IDs.
 * StringProvider uses a language-specific Context and leaves the global
 * Locale unchanged. de-DE also inherits the shared German values from
 * values-de.
 *
 * The data layer keeps English diagnostic messages, causes and HTTP status.
 * Only userMessageOr at the presentation boundary resolves English or
 * German user texts.
 */
