package de.rogallab.mobile.shared.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the current access token to requests of the associated API client.
 * The caller supplies a thread-safe, non-blocking token lookup.
 * Token acquisition and refresh are handled outside this interceptor.
 */
class BearerTokenInterceptor(
   private val _accessToken: () -> String?,
) : Interceptor {

   override fun intercept(chain: Interceptor.Chain): Response {
      val originalRequest = chain.request()

      // Preserve authorization explicitly supplied for this request.
      if (originalRequest.header("Authorization") != null) {
         return chain.proceed(originalRequest)
      }

      // Read the current token for every request instead of capturing
      // the session value when the interceptor is constructed.
      val token = _accessToken()
         ?.takeIf { it.isNotBlank() }

      // Without a token, send the request unchanged.
      // The server decides whether anonymous access is permitted.
      if (token == null) {
         return chain.proceed(originalRequest)
      }

      // Set one Authorization header centrally for authenticated requests.
      val request = originalRequest.newBuilder()
         .header("Authorization", "Bearer $token")
         .build()

      return chain.proceed(request)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Der Interceptor ergänzt den Authorization-Header zentral.
 *   Webservice-Methoden und Repository müssen den Token nicht übergeben.
 *
 * - Die App stellt über DI eine Funktion bereit, die den aktuellen
 *   Access-Token liefert. Shared kennt weder Login noch konkrete
 *   Token-Speicherung. Der gelieferte Wert enthält nur den Token,
 *   ohne das Präfix "Bearer ".
 *
 * - Die Funktion wird bei jedem Request aufgerufen. Dadurch kann auch
 *   ein langlebiger Interceptor Änderungen der Sitzung berücksichtigen.
 *   Der Zugriff muss threadsicher sein und darf keine blockierenden
 *   Speicherzugriffe oder Login-Requests ausführen.
 *
 * - Ohne Token bleibt der Request unverändert. Das bedeutet nicht,
 *   dass kein Request stattfindet: Der Server kann anonymen Zugriff
 *   erlauben oder einen Authentifizierungsfehler zurückgeben.
 *
 * - Ein bereits gesetzter Authorization-Header wird beibehalten.
 *   Der Token-Lieferant allein kann diesen Header daher nicht entfernen.
 *
 * - Der Interceptor gehört ausschließlich zum Client der vorgesehenen
 *   API. Bearer-Tokens werden über HTTPS übertragen und dürfen nicht
 *   in Logs erscheinen. Die Logging-Konfiguration muss den
 *   Authorization-Header entsprechend ausblenden.
 *
 * - Das Anhängen eines Tokens und dessen Erneuerung sind getrennte
 *   Aufgaben. Dieser Interceptor führt keinen automatischen Refresh aus.
 *
 * Lernziele:
 *
 * - Veränderliche Sitzungsdaten über einen Funktionsparameter beziehen.
 * - Authentifizierungsmechanik und Sitzungsverwaltung trennen.
 * - Unveränderte Requests von unterdrückten Requests unterscheiden.
 */