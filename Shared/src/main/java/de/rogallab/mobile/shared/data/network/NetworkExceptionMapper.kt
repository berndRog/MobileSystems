package de.rogallab.mobile.shared.data.network

import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import retrofit2.HttpException

/**
 * Ordnet Transport- und HTTP-Fehler der NetworkException-Hierarchie zu.
 * Die technische Ursache bleibt bei neu klassifizierten Fehlern erhalten.
 */
class NetworkExceptionMapper {

   /**
    * Klassifiziert [throwable]. Gibt bereits klassifizierte und unbekannte
    * Fehler unverändert zurück.
    * @throws CancellationException Wenn die übergebene Exception
    *    einen Coroutine-Abbruch meldet.
    */
   fun map(throwable: Throwable): Throwable =
      when {
         throwable is CancellationException -> throw throwable

         throwable is NetworkException -> throwable

         throwable is SocketTimeoutException || throwable.isOkHttpCallTimeout() ->
            NetworkTimeoutException(
               message = "Network timeout",
               cause = throwable,
            )

         throwable is ConnectException || throwable is UnknownHostException ->
            ServerUnreachableException(
               message = "Server unreachable",
               cause = throwable,
            )

         throwable is HttpException ->
            HttpRequestException(
               code = throwable.code(),
               message = "HTTP ${throwable.code()}",
               cause = throwable,
            )

         throwable is IOException ->
            NetworkRequestException(
               message = "Network request failed",
               cause = throwable,
            )

         else -> throwable
      }

   // In OkHttp 5.5.1 erzeugt RealCall.timeoutExit die Exception
   // InterruptedIOException("timeout").
   // OkHttp stellt dafür keinen eigenen öffentlichen Exception-Typ bereit.
   // Darum prüft der Mapper für diese Version die exakte Klasse und Meldung.
   // Bei einem OkHttp-Update den Erzeugungspfad und den zugehörigen
   // Test erneut prüfen.
   // https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/commonJvmAndroid/kotlin/okhttp3/internal/connection/RealCall.kt
   private fun Throwable.isOkHttpCallTimeout(): Boolean =
      javaClass == InterruptedIOException::class.java && message == "timeout"
}

/*
 * Didaktik
 * Der Mapper ordnet technische Fehler ein. Er braucht dafür keinen Context
 * und keine Ressourcen. Texte für Nutzer entstehen erst in der UI.
 *
 * Cancellation steuert den Ablauf und wird unverändert weitergeworfen.
 * Eine schon eingeordnete NetworkException bleibt dieselbe Instanz. Dieser
 * Zweig steht deshalb vor der allgemeinen IOException.
 *
 * cause hält die ursprüngliche Exception mit ihrer Meldung. Der HTTP-Status
 * steht zusätzlich als eigener Wert bereit.
 *
 * Der Mapper erkennt Socket-Timeout und Call-Timeout von OkHttp. Nicht jede
 * InterruptedIOException ist aber ein Timeout. Unbekannte Fehler, etwa bei
 * der Serialisierung, bleiben unverändert.
 *
 * Lernziele
 * - Sie können technische Fehler in wenige Klassen einordnen.
 * - Sie können begründen, warum Cancellation nicht eingeordnet wird.
 */
