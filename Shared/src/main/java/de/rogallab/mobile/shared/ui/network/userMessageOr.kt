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
 * Liefert eine lokalisierte Meldung für klassifizierte Netzwerkfehler.
 * @param fallback Fachliche Ersatzmeldung für alle anderen Fehler.
 * @param stringProvider Löst die Ressourcen in der aktuellen
 *    Sprachkonfiguration auf.
 * @throws CancellationException Wenn diese Exception einen Coroutine-Abbruch
 *   meldet. Der Abbruch wird vor der Ressourcenabfrage weitergegeben.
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

   // Die allgemeine HTTP-Fehlermeldung setzt den Statuscode
   // als Formatargument ein.
   return if (networkException is HttpRequestException && resId == R.string.error_http_request) {
      stringProvider.getString(resId, networkException.code)
   } else {
      stringProvider.getString(resId)
   }
}

/*
 * Didaktik und Lernziele
 *
 * Data klassifiziert technische Fehler und behält Ursache und HTTP-Status
 * zur Diagnose. Die Präsentation kann dadurch etwa zwischen ungültiger Anfrage,
 * fehlender Ressource und allgemeinem Serverfehler unterscheiden.
 * userMessageOr(...) liest den passenden Text aus den Ressourcen. In values
 * liegen die englischen Standardtexte und in values-de die deutschen Texte.
 * Allgemeine HTTP-Fehler verwenden %1$d für den Status.
 *
 * Die fachliche Interpretation bleibt im Repository oder im Feature.
 * Beispiel: Ein Repository kann HTTP 404 für findById als gültiges
 * null-Ergebnis behandeln.
 */
