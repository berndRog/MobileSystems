package de.rogallab.mobile.shared.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Setzt für Requests des zugehörigen Clients den Header `X-Api-Key`. Ein nicht
 * leerer Schlüssel ersetzt einen bereits vorhandenen Header dieses Namens.
 * Bei leerem oder ausschließlich aus Leerzeichen bestehendem Schlüssel bleibt
 * der Request unverändert.
 */
class ApiKeyInterceptor(
   private val _apiKey: String,
) : Interceptor {
   override fun intercept(chain: Interceptor.Chain): Response {
      val originalRequest = chain.request()
      // Ohne konfigurierten API-Schlüssel geht der ursprüngliche
      // Request unverändert weiter.
      if (_apiKey.isBlank()) return chain.proceed(originalRequest)

      // header ersetzt den bisherigen Wert, damit der Request genau
      // einen API-Key-Header enthält.
      val request = originalRequest.newBuilder()
         .header("X-Api-Key", _apiKey)
         .build()

      return chain.proceed(request)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Ein Interceptor bündelt die Authentifizierung über einen API-Schlüssel.
 *   So bleiben die Webservice-Methoden auf fachliche Requests beschränkt.
 * - Die App liefert den Schlüssel aus ihrer Konfiguration
 *   und registriert diesen Interceptor am Client der vorgesehenen API.
 *   networkModule fügt die zusätzlichen Interceptors vor dem HTTP-Logger ein.
 * - Das Maskieren von X-Api-Key schützt den Header-Wert im Log. Der übertragene
 *   Header und die Inhalte von Requests und Responses bleiben davon unabhängig.
 */
