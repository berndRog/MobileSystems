package de.rogallab.mobile.shared.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import de.rogallab.mobile.shared.domain.utilities.Alog
import okhttp3.HttpUrl.Companion.toHttpUrl

class ConnectionChecker(
   context: Context,
   private val _policy: ConnectionPolicy,
) {
   private val _cm: ConnectivityManager =
      context.getSystemService(ConnectivityManager::class.java)

   fun checkConnection() {

      if (_policy == ConnectionPolicy.NONE) return

      // Aktives Standardnetzwerk mit Transporttypen und Fähigkeiten
      val network = _cm.activeNetwork
         ?: throw NoNetworkConnectionException()
      val caps = _cm.getNetworkCapabilities(network)
         ?: throw NoNetworkConnectionException()

      // Die Netzwerkanforderungen gemäß der konfigurierten Policy prüfen.
      when (_policy) {

         ConnectionPolicy.NONE -> Unit

         ConnectionPolicy.LOCAL_NETWORK -> { // WLAN oder Ethernet voraussetzen.
            val hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val hasEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            if(!hasWifi && !hasEthernet)   throw NoLocalNetworkException()
         }

         ConnectionPolicy.INTERNET -> {
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
//            Alog.d("<-ConnectionChecker", "active=${_cm.activeNetwork} internet=$hasInternet " +
//               "validated=$isValidated caps=$caps")
            if (!hasInternet || !isValidated) throw NoInternetConnectionException()
         }
      }
   }

   companion object {
      // Die ConnectionPolicy ohne DNS-Abfrage aus der Server-URL ableiten.
      fun policyFor(baseUrl: String): ConnectionPolicy {
         val host = baseUrl.toHttpUrl().host

         return when {
            // Loopback-Verbindungen, etwa über adb reverse.
            host == "localhost" || host == "127.0.0.1" || host == "::1" -> ConnectionPolicy.NONE

            // Spezielle Adresse des Entwicklungshosts im Android-Emulator.
            host == "10.0.2.2" -> ConnectionPolicy.NONE

            // Private IPv4-Adressen und lokale Hostnamen.
            isPrivateIpv4(host) || host.endsWith(".local")
               -> ConnectionPolicy.LOCAL_NETWORK

            // Für alle anderen Hosts erforderlichen Internetzugriff annehmen.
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