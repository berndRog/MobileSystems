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
 * Didaktik
 * Netzwerk ist nicht gleich Internet. Der ConnectivityManager liefert das
 * Netzwerk, das Android gerade nutzt. NetworkCapabilities beschreibt seine
 * Art, etwa WLAN, Ethernet, Mobilfunk oder VPN, und seine Fähigkeiten.
 * NET_CAPABILITY_INTERNET heißt: Das Netzwerk ist für Internet eingerichtet.
 * NET_CAPABILITY_VALIDATED heißt: Android hat den Zugang auch geprüft.
 *
 * Welche Prüfung sinnvoll ist, hängt vom Weg zum REST-Server ab:
 *
 *    NONE          -> keine Prüfung, etwa für den Emulator auf dem
 *                     eigenen Rechner
 *    LOCAL_NETWORK -> WLAN oder Ethernet, Internet ist nicht nötig
 *    INTERNET      -> von Android bestätigter Internetzugang
 *
 * Die Policy beschreibt die Anforderung. Der Checker setzt sie technisch um.
 * Die Policy ergibt sich aus dem Host der baseUrl. Dafür wird nur der Text
 * gelesen, ohne DNS und ohne Netzwerk. Die Regeln für lokale und öffentliche
 * Adressen sind bewusst einfach.
 *
 * Fehlt etwas, wirft der Checker eine Exception:
 *
 *    NoNetworkConnectionException  -> kein aktives Netzwerk
 *    NoLocalNetworkException       -> weder WLAN noch Ethernet
 *    NoInternetConnectionException -> kein bestätigtes Internet
 *
 * Die englische Meldung dient der Diagnose. Den Text für Nutzer liefert
 * später userMessageOr in der UI.
 *
 * Die Prüfung hat Grenzen. Sie sieht nur das aktive Netzwerk. Sie sagt
 * nicht, ob der Server erreichbar ist. Bis zum Request kann sich das
 * Netzwerk ändern. Auch bei NONE erkennt OkHttp Verbindungsfehler. Die
 * Prüfung ergänzt also die normale Fehlerbehandlung, ersetzt sie aber nicht.
 *
 * Lernziele
 * - Sie können Netzwerk, Internet und Erreichbarkeit des Servers
 *   unterscheiden.
 * - Sie können die passende ConnectionPolicy für eine Umgebung wählen.
 */