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
 * Didaktik
 * Ein Interceptor hängt den API-Schlüssel an jeden Request. Die Methoden des
 * Webservice beschreiben dadurch nur fachliche Requests.
 *
 * Die App liest den Schlüssel aus ihrer Konfiguration. Sie registriert den
 * Interceptor nur am Client für diese API. networkModule fügt ihn vor dem
 * HTTP-Logger ein.
 *
 * Im Log ist X-Api-Key maskiert. Der gesendete Header bleibt unverändert.
 *
 * Lernziele
 * - Sie können mit einem Interceptor jeden Request ergänzen.
 * - Sie können einen geheimen Header im Log verbergen.
 */
