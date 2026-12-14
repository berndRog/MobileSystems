package de.rogallab.mobile.shared.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Wendet [ConnectionChecker] vor der Weitergabe eines OkHttp-Requests an.
 * Scheitert die Prüfung, wird die Exception weitergegeben und der Interceptor
 * ruft proceed nicht auf.
 */
class ConnectionInterceptor(
   private val _connectionChecker: ConnectionChecker,
) : Interceptor {

   override fun intercept(
      chain: Interceptor.Chain
   ): Response {
      _connectionChecker.checkConnection()
      return chain.proceed(chain.request())
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Als Application Interceptor prüft er das Netzwerk zu Beginn
 *    jedes OkHttp-Aufrufs.
 * - Die ConnectionPolicy legt fest, welche Verbindung dafür ausreicht.
 *   Ohne Vorabprüfung entscheidet der Verbindungsversuch über den Erfolg.
 * - Schlägt checkConnection() fehl, wird der Request nicht ausgeführt und die
 *   entsprechende IOException bis zum Repository weitergereicht.
 */
