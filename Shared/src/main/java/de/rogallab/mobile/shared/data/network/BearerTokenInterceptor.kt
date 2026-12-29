package de.rogallab.mobile.shared.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Setzt den Authorization-Header mit dem aktuellen Access Token, falls der
 * Request keinen eigenen Header enthält und ein nicht leeres Token vorliegt.
 * @param _accessToken Threadsichere, nicht blockierende Abfrage des Tokens
 *   ohne Bearer-Präfix. Die Anwendung beschafft und erneuert das Token
 *   außerhalb des Interceptors.
 */
class BearerTokenInterceptor(
   private val _accessToken: () -> String?,
) : Interceptor {

   override fun intercept(chain: Interceptor.Chain): Response {
      val originalRequest = chain.request()

      // Ein ausdrücklich gesetzter Authorization-Header hat Vorrang.
      if (originalRequest.header("Authorization") != null) {
         return chain.proceed(originalRequest)
      }

      // Ein langlebiger Interceptor liest den aktuellen Sitzungswert erst dann,
      // wenn ihm der Request keinen Authorization-Header vorgibt.
      val token = _accessToken()
         ?.takeIf { it.isNotBlank() }

      // Ohne Token läuft der Request unverändert weiter.
      // Ob anonymer Zugriff zulässig ist, entscheidet der Server.
      if (token == null) {
         return chain.proceed(originalRequest)
      }

      // Der Authorization-Header erhält das Bearer-Präfix erst hier.
      val request = originalRequest.newBuilder()
         .header("Authorization", "Bearer $token")
         .build()

      return chain.proceed(request)
   }
}

/*
 * Didaktik
 * Dependency Injection kann auch eine Funktion übergeben. Die App bestimmt
 * so, woher das aktuelle Token kommt. Der Client bleibt über mehrere
 * Anmeldungen hinweg nutzbar.
 *
 * Interceptor und Logger richtet die App zusammen ein. Der Logger maskiert
 * den Authorization-Header. Der Client ist nur für diese API gedacht. Der
 * Header geht über HTTPS mit dem Request.
 *
 * Lernziele
 * - Sie können ein wechselndes Token über eine Funktion bereitstellen.
 */