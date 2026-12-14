package de.rogallab.mobile.shared.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import de.rogallab.mobile.shared.domain.utilities.Alog
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * Prüft Androids aktives Standardnetz anhand einer [ConnectionPolicy]. Für die
 * Prüfung der Netzwerkeigenschaften benötigt die App ACCESS_NETWORK_STATE.
 */
class ConnectionChecker(
   context: Context,
   private val _policy: ConnectionPolicy,
) {
   private val _cm: ConnectivityManager =
      context.getSystemService(ConnectivityManager::class.java)

   /**
    * Kehrt bei NONE sofort zurück. Andernfalls prüft die Funktion
    * das aktive Standardnetz.
    * @throws NoNetworkConnectionException Wenn Netzwerk
    *    oder NetworkCapabilities fehlen.
    * @throws NoLocalNetworkException Wenn LOCAL_NETWORK verlangt wird und WLAN
    *    sowie Ethernet fehlen.
    * @throws NoInternetConnectionException Wenn INTERNET verlangt wird
    *    und Android den Internetzugang nicht bestätigt.
    */
   fun checkConnection() {

      if (_policy == ConnectionPolicy.NONE) return

      // Die Prüfung bezieht sich auf das aktuelle Standardnetzwerk von Android.
      val network = _cm.activeNetwork
         ?: throw NoNetworkConnectionException()
      val caps = _cm.getNetworkCapabilities(network)
         ?: throw NoNetworkConnectionException()

      // Eine lokale Verbindung braucht keinen von Android
      // validierten Internetzugang.
      when (_policy) {

         ConnectionPolicy.NONE -> Unit

         // Für das lokale Netz genügt WLAN oder Ethernet.
         ConnectionPolicy.LOCAL_NETWORK -> {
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
      /**
       * Leitet die voreingestellte Policy aus dem Host der HTTP- oder HTTPS-URL
       * ab. Die Zuordnung verwendet nur die Adresse und führt keine
       * DNS- oder Erreichbarkeitsprüfung durch.
       * @throws IllegalArgumentException Wenn [baseUrl] keine gültige
       *    HTTP- oder HTTPS-URL ist.
       */
      fun policyFor(baseUrl: String): ConnectionPolicy {
         val host = baseUrl.toHttpUrl().host

         return when {
            // Für Loopback-Verbindungen, etwa über adb reverse,
            // entfällt die Vorabprüfung.
            host == "localhost" || host == "127.0.0.1" || host == "::1" -> ConnectionPolicy.NONE

            // Diese Emulator-Adresse verweist auf den Entwicklungsrechner.
            host == "10.0.2.2" -> ConnectionPolicy.NONE

            // Für private IPv4-Adressen und .local-Hosts wählt
            // die Voreinstellung LOCAL_NETWORK.
            isPrivateIpv4(host) || host.endsWith(".local")
               -> ConnectionPolicy.LOCAL_NETWORK

            // Für alle anderen Hosts setzt die Voreinstellung
            // Internetzugang voraus.
            else -> ConnectionPolicy.INTERNET
         }
      }

      // Prüft die privaten IPv4-Bereiche nach RFC 1918.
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
 * - NoLocalNetworkException signalisiert, dass das aktive Netzwerk
 *   die Anforderungen der LOCAL_NETWORK-Policy nicht erfüllt.
 *   Die technische englische Meldung dient der Diagnose; userMessageOr löst
 *   den Benutzertext erst in Shared/UI lokalisiert auf.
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