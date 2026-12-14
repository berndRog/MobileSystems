package de.rogallab.mobile.shared.ui.network

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkRequestException
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.shared.data.network.NoInternetConnectionException
import de.rogallab.mobile.shared.data.network.NoLocalNetworkException
import de.rogallab.mobile.shared.data.network.NoNetworkConnectionException
import de.rogallab.mobile.shared.data.network.ServerUnreachableException
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class UserMessageLocalizationTest {
   private val failures = listOf(
      NoNetworkConnectionException(),
      NoLocalNetworkException(),
      NoInternetConnectionException(),
      NetworkTimeoutException("technical timeout"),
      ServerUnreachableException("technical server"),
      NetworkRequestException("technical IO"),
   ) + listOf(400, 401, 403, 404, 409, 429, 500, 503, 599, 418).map {
      HttpRequestException(it, "technical HTTP")
   }

   private fun messages(): List<String> {
      val strings = StringProvider(ApplicationProvider.getApplicationContext<Context>())
      return failures.map { it.userMessageOr("feature fallback", strings) }
   }

   @Test @Config(qualifiers = "en")
   fun englishResources_coverEveryTypeAndHttpCategory() {
      assertEquals(listOf(
         "No network connection",
         "No local network connection",
         "No internet connection",
         "Network timeout",
         "Server unreachable",
         "Network request failed",
         "The request is invalid.",
         "Authentication is required.",
         "You do not have permission to perform this action.",
         "The requested resource was not found.",
         "The request conflicts with the current data. Please reload and try again.",
         "Too many requests. Please try again later.",
         "A server error occurred. Please try again later.",
         "A server error occurred. Please try again later.",
         "A server error occurred. Please try again later.",
         "HTTP error (418)",
      ), messages())
   }

   @Test @Config(qualifiers = "de")
   fun germanResources_coverEveryTypeAndHttpCategory() {
      assertEquals(listOf(
         "Keine Netzwerkverbindung",
         "Keine lokale Netzwerkverbindung",
         "Keine Internetverbindung",
         "Zeitüberschreitung der Netzwerkverbindung",
         "Server nicht erreichbar",
         "Netzwerkanfrage fehlgeschlagen",
         "Die Anfrage ist ungültig.",
         "Eine Authentifizierung ist erforderlich.",
         "Sie haben keine Berechtigung für diese Aktion.",
         "Die angeforderte Ressource wurde nicht gefunden.",
         "Die Anfrage steht im Konflikt mit den aktuellen Daten. Bitte neu laden und erneut versuchen.",
         "Zu viele Anfragen. Bitte versuchen Sie es später erneut.",
         "Ein Serverfehler ist aufgetreten. Bitte versuchen Sie es später erneut.",
         "Ein Serverfehler ist aufgetreten. Bitte versuchen Sie es später erneut.",
         "Ein Serverfehler ist aufgetreten. Bitte versuchen Sie es später erneut.",
         "HTTP-Fehler (418)",
      ), messages())
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Zusätzlich zu Tests mit IStringProvider-Fakes wird die tatsächliche
 *   Ressourcenauflösung auf Deutsch und Englisch einschließlich
 *   Formatargumenten geprüft. Technische Texte dürfen in keinem
 *   der Ergebnisse erscheinen.
 */
