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
 * Didaktik
 * Als Application Interceptor prüft er das Netzwerk vor jedem Aufruf von
 * OkHttp. Die ConnectionPolicy legt fest, welche Verbindung genügt. Ohne
 * diese Prüfung zeigt erst der Verbindungsversuch, ob es klappt.
 *
 * Scheitert checkConnection(), läuft der Request nicht. Die IOException
 * erreicht das Repository.
 *
 * Lernziele
 * - Sie können eine Prüfung vor jedem Request einbauen.
 */
