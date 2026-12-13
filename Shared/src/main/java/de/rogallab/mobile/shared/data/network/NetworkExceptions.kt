package de.rogallab.mobile.shared.data.network

import java.io.IOException

// Common base class for all classified network errors.
// The sealed hierarchy defines a restricted set of network error types.
sealed class NetworkException(
   message: String,
   cause: Throwable? = null,
) : IOException(message, cause)

// The active network does not meet the local network policy
// because it uses neither Wi-Fi nor Ethernet.
class NoLocalNetworkException(
   message: String = "No active Wi-Fi or Ethernet connection",
) : NetworkException(message)

// No active network connection or network capabilities are available.
class NoNetworkConnectionException(
   message: String = "No active network connection",
) : NetworkException(message)

// The active network does not provide validated internet access.
class NoInternetConnectionException(
   message: String = "No validated internet connection",
) : NetworkException(message)

// A network operation exceeded its configured timeout.
class NetworkTimeoutException(
   message: String,
   cause: Throwable? = null,
) : NetworkException(message, cause)

// A connection to the target server could not be established.
class ServerUnreachableException(
   message: String,
   cause: Throwable? = null,
) : NetworkException(message, cause)

// The server returned an unsuccessful HTTP response.
class HttpRequestException(
   val code: Int,
   message: String,
   cause: Throwable? = null,
) : NetworkException(message, cause)

// A network request failed for another reason that could not
// be assigned to a more specific network error type.
class NetworkRequestException(
   message: String,
   cause: Throwable? = null,
) : NetworkException(message, cause)

/*
 * Didaktik und Lernziele
 *
 * Gemeinsame Exception-Hierarchie
 * - Technische Netzwerkfehler werden in Shared durch eine gemeinsame
 *   NetworkException-Hierarchie beschrieben.
 * - Die sealed class definiert eine geschlossene Hierarchie
 *   klassifizierter Netzwerkfehler.
 * - Durch die Ableitung von IOException lassen sich die Exceptions
 *   in die Fehlerbehandlung von OkHttp und Retrofit integrieren.
 * - Die ursprüngliche Fehlerursache kann über cause erhalten bleiben
 *   und steht damit weiterhin für Logging und Fehleranalyse zur Verfügung.
 *
 * Fehler bei der Netzwerkprüfung (ConnectionChecker)
 * - NoNetworkConnectionException:
 *   Kein aktives Netzwerk oder keine NetworkCapabilities verfügbar.
 * - NoLocalNetworkException:
 *   Das aktive Netzwerk erfüllt nicht die LOCAL_NETWORK-Policy
 *   (weder WLAN noch Ethernet).
 * - NoInternetConnectionException:
 *   Das aktive Netzwerk verfügt über keinen bestätigten Internetzugang.
 *
 * Fehler bei der Ausführung eines HTTP-Requests
 * - NetworkTimeoutException:
 *   Die konfigurierte Zeitbegrenzung wurde überschritten.
 * - ServerUnreachableException:
 *   Eine Verbindung zum REST-Server konnte nicht aufgebaut werden.
 * - HttpRequestException:
 *   Der REST-Server hat mit einem nicht erfolgreichen HTTP-Status
 *   geantwortet.
 * - NetworkRequestException:
 *   Sonstiger, nicht genauer klassifizierter Netzwerkfehler.
 *
 * Abstraktion technischer Fehler
 * - Die Data-Schicht klassifiziert technische Netzwerkfehler und
 *   überführt sie in anwendungseigene Exceptions.
 * - Die ViewModels müssen dadurch weder OkHttp-, Retrofit- noch
 *   Android-Netzwerkklassen kennen.
 * - Die gemeinsame Exception-Hierarchie ermöglicht eine einheitliche
 *   Fehlerbehandlung in unterschiedlichen Features und Projekten.
 *
 * Technische Informationen und Benutzermeldungen
 * - message beschreibt den technischen Fehler; cause erhält die ursprüngliche
 *   Ursache für Logging und Fehleranalyse.
 * - HttpRequestException.code ermöglicht die Auswertung des HTTP-Status,
 *   ohne dass die Präsentationsschicht Retrofit kennen muss.
 * - Die Exceptions enthalten keine lokalisierten Benutzermeldungen.
 * - userMessageOr(...) in Shared/UI löst anhand des Exception-Typs und
 *   HTTP-Status eine String-Ressource über IStringProvider auf.
 * - Nicht klassifizierte Fehler verwenden den fachlichen Fallback der UI.
 *
 * Grenzen der Netzwerkprüfung
 * - Netzwerkverfügbarkeit, Internetverfügbarkeit und Erreichbarkeit
 *   eines REST-Servers sind unterschiedliche Eigenschaften.
 * - Auch nach erfolgreicher Netzwerkprüfung kann ein HTTP-Request
 *   fehlschlagen.
 * - Die Netzwerkprüfung ergänzt die Fehlerbehandlung bei der
 *   Ausführung eines HTTP-Requests, ersetzt sie aber nicht.
 */