package de.rogallab.mobile.shared.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.IOException

class ConnectionChecker(
   context: Context,
   private val _policy: ConnectionPolicy,
) {
   private val _connectivityManager: ConnectivityManager =
      context.getSystemService(ConnectivityManager::class.java)

   fun checkConnection() {
      // Skip network checks for loopback and emulator host connections.
      if (_policy == ConnectionPolicy.NONE) return

      // Obtain the currently active default network.
      val network = _connectivityManager.activeNetwork
         ?: throw NoNetworkConnectionException()

      // Obtain the transport types and capabilities of the active network.
      val capabilities = _connectivityManager.getNetworkCapabilities(network)
         ?: throw NoNetworkConnectionException()

      // Check the network requirements according to the configured policy.
      when (_policy) {

         ConnectionPolicy.LOCAL_NETWORK -> {
            // Require Wi-Fi or Ethernet, but no internet access.
            val isLocal =
               capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                  capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)

            if (!isLocal)
               throw NoLocalNetworkException()
         }

         ConnectionPolicy.INTERNET -> {
            // Check whether the network is configured for internet access.
            val hasInternet =
               capabilities.hasCapability(
                  NetworkCapabilities.NET_CAPABILITY_INTERNET
               )

            // Check whether Android has successfully validated internet access.
            val isValidated =
               capabilities.hasCapability(
                  NetworkCapabilities.NET_CAPABILITY_VALIDATED
               )

            if (!hasInternet || !isValidated)
               throw NoInternetConnectionException()
         }

         // No network requirements to check.
         ConnectionPolicy.NONE -> Unit
      }
   }

   companion object {

      // Derive the connection policy from the server URL without DNS lookup.
      fun policyFor(baseUrl: String): ConnectionPolicy {
         val host = baseUrl.toHttpUrl().host

         return when {
            // Loopback connections, e.g. using adb reverse.
            host == "localhost" || host == "127.0.0.1" || host == "::1"
               -> ConnectionPolicy.NONE

            // Special address of the development host in the Android emulator.
            host == "10.0.2.2"
               -> ConnectionPolicy.NONE

            // Private IPv4 addresses and local hostnames.
            isPrivateIpv4(host) || host.endsWith(".local")
               -> ConnectionPolicy.LOCAL_NETWORK

            // Assume internet access is required for all other hosts.
            else -> ConnectionPolicy.INTERNET
         }
      }

      // Identify private IPv4 address ranges (RFC 1918).
      private fun isPrivateIpv4(host: String): Boolean {
         val p = host.split(".").mapNotNull { it.toIntOrNull() }
         if (p.size != 4) return false

         return p[0] == 10 ||
            (p[0] == 172 && p[1] in 16..31) ||
            (p[0] == 192 && p[1] == 168)
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * Netzwerk- und Internetverbindung
 * - ConnectivityManager ermöglicht den Zugriff auf das aktuell von Android
 *   verwendete Standardnetzwerk.
 * - NetworkCapabilities beschreibt die Transportarten (WLAN, Ethernet,
 *   Mobilfunk, VPN) und die Fähigkeiten eines Netzwerks.
 * - NET_CAPABILITY_INTERNET bedeutet, dass das Netzwerk grundsätzlich
 *   für den Internetzugang eingerichtet ist.
 * - NET_CAPABILITY_VALIDATED bedeutet, dass Android den Internetzugang
 *   erfolgreich überprüft hat.
 * - Eine Netzwerkverbindung ist nicht gleichbedeutend mit einer
 *   Internetverbindung.
 *
 * Konfigurierbare Netzwerkprüfung
 * - Die erforderliche Netzwerkprüfung hängt vom Standort und vom
 *   Verbindungsweg zum REST-Server ab.
 * - ConnectionPolicy.NONE:
 *   Keine Vorabprüfung bei Loopback-Verbindungen oder beim Zugriff
 *   auf den Entwicklungsrechner aus dem Android-Emulator.
 * - ConnectionPolicy.LOCAL_NETWORK:
 *   WLAN oder Ethernet wird vorausgesetzt, Internetzugang dagegen nicht.
 * - ConnectionPolicy.INTERNET:
 *   Ein von Android bestätigter Internetzugang wird vorausgesetzt.
 * - Die ConnectionPolicy trennt die Anforderungen an die Netzwerkverbindung
 *   von der technischen Implementierung der Netzwerkprüfung.
 *
 * Automatische Konfiguration
 * - Die ConnectionPolicy wird anhand des Hosts der baseUrl abgeleitet.
 * - Die Auswertung erfolgt ausschließlich syntaktisch, ohne DNS-Abfrage
 *   und ohne Netzwerkkommunikation.
 * - Die automatische Ableitung basiert auf vereinfachten Annahmen über
 *   lokale und öffentliche Serveradressen.
 *
 * Fehlerbehandlung
 * - NoNetworkConnectionException signalisiert ein fehlendes aktives
 *   Netzwerk oder fehlende Informationen über dessen Fähigkeiten.
 * - NoLocalNetworkException signalisiert, dass das aktive Netzwerk die Anforderungen
 *   der LOCAL_NETWORK-Policy nicht erfüllt. Die technische englische Meldung dient
 *   der Diagnose; userMessageOr löst den Benutzertext erst in Shared/UI lokalisiert auf.
 * - NoInternetConnectionException signalisiert einen fehlenden oder
 *   nicht bestätigten Internetzugang.
 * - Durch die Vorabprüfung können ungeeignete Netzwerkverbindungen
 *   frühzeitig erkannt werden.
 *
 * Grenzen der Netzwerkprüfung
 * - Die Prüfung betrachtet ausschließlich das aktive Standardnetzwerk.
 * - Eine erfolgreiche Netzwerkprüfung garantiert nicht die Erreichbarkeit
 *   des REST-Servers.
 * - Zwischen Netzwerkprüfung und HTTP-Request kann sich der Zustand
 *   der Netzwerkverbindung ändern.
 * - Auch bei ConnectionPolicy.NONE werden Verbindungsfehler durch
 *   OkHttp erkannt.
 * - Die Netzwerkprüfung ergänzt die reguläre Fehlerbehandlung,
 *   ersetzt sie aber nicht.
 */