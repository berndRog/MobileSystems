package de.rogallab.mobile.shared.ui.network

import de.rogallab.mobile.shared.R
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkException
import de.rogallab.mobile.shared.data.network.NetworkRequestException
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.shared.data.network.NoInternetConnectionException
import de.rogallab.mobile.shared.data.network.NoLocalNetworkException
import de.rogallab.mobile.shared.data.network.NoNetworkConnectionException
import de.rogallab.mobile.shared.data.network.ServerUnreachableException
import de.rogallab.mobile.shared.domain.IStringProvider
import kotlin.coroutines.cancellation.CancellationException

/**
 * Resolves classified network failures through Shared's localized Android resources.
 * The provider supplies the current language; technical messages and causes stay intact
 * for diagnosis. Unknown failures use the caller's localized feature fallback.
 * Cancellation propagates before any resource lookup or user-visible feedback.
 */
fun Throwable.userMessageOr(
   fallback: String,
   stringProvider: IStringProvider,
): String {
   if (this is CancellationException) throw this
   val networkException = this as? NetworkException ?: return fallback

   val resId = when (networkException) {
      is NoNetworkConnectionException -> R.string.error_no_network_connection
      is NoLocalNetworkException -> R.string.error_no_local_network_connection
      is NoInternetConnectionException -> R.string.error_no_internet_connection
      is NetworkTimeoutException -> R.string.error_network_timeout
      is ServerUnreachableException -> R.string.error_server_unreachable
      is HttpRequestException -> when (networkException.code) {
         400 -> R.string.error_http_bad_request
         401 -> R.string.error_http_unauthorized
         403 -> R.string.error_http_forbidden
         404 -> R.string.error_http_not_found
         409 -> R.string.error_http_conflict
         429 -> R.string.error_http_too_many_requests
         in 500..599 -> R.string.error_http_server
         else -> R.string.error_http_request
      }
      is NetworkRequestException -> R.string.error_network_request
   }

   // The generic HTTP resource includes the status code as a format argument.
   return if (networkException is HttpRequestException && resId == R.string.error_http_request) {
      stringProvider.getString(resId, networkException.code)
   } else {
      stringProvider.getString(resId)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Data-Schicht klassifiziert Fehler und erhält technische Meldung, Ursache
 *   und HTTP-Status. Diese Informationen dienen Logging und Fehleranalyse.
 * - Erst die Präsentationsschicht ordnet alle sieben Exception-Typen vollständig
 *   String-Ressourcen zu. Neue Typen erfordern dadurch eine bewusste UI-Zuordnung.
 * - IStringProvider löst Ressourcen in der aktuellen Sprache auf und ermöglicht
 *   Tests ohne Android-Context. Technische Exception-Meldungen werden nie angezeigt.
 * - HTTP-Statuscodes erlauben differenzierte Meldungen ohne Retrofit-Abhängigkeit.
 *   Die fachliche Entscheidung, etwa HTTP 404 als erfolgreiches null-Ergebnis
 *   bei findById zu behandeln, verbleibt im Repository.
 * - Für nicht klassifizierte Fehler bleibt der fachliche Fallback erhalten.
 *   Cancellation wird weder lokalisiert noch als Benutzerfehler behandelt.
 * - Shared/res/values enthält die englischen Standardtexte, values-de deren
 *   deutsche Übersetzungen. Die bestehenden error_*-Namen werden gemeinsam genutzt;
 *   für allgemeine HTTP-Fehler wird der Status über %1$d formatiert.
 * - UiState und einmalige Effects verwenden in allen Retrofit-Apps dieselbe
 *   Auflösung an der Präsentationsgrenze. Fachliche Fallbacks bleiben in den Apps.
 * - EffectDispatcher übernimmt weiterhin Logging und Effect-Versand; diese
 *   Funktion übernimmt ausschließlich die gemeinsame Meldungsauflösung.
 */
