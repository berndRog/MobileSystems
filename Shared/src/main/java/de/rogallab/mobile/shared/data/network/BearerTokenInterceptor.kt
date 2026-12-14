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
 * Didaktik und Lernziele
 *
 * Dependency Injection kann auch eine Funktion übergeben. So bleibt der Client
 * über mehrere Sitzungen hinweg verwendbar, während die Anwendung die Herkunft
 * des aktuellen Tokens bestimmt.
 *
 * Authentifizierung und Logging gehören zusammen konfiguriert. Der Client ist
 * auf die vorgesehene API beschränkt. Der Authorization-Header gehört bei HTTPS
 * in den Request und wird im Log maskiert.
 */