package de.rogallab.mobile.shared.data.network

import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class NetworkExceptionMapperTest {
   private val mapper = NetworkExceptionMapper()

   @Test fun classifiedFailures_preserveAllSevenInstancesAndTheirDetails() {
      val cause = IOException("original cause")
      val failures = listOf(
         NoNetworkConnectionException("network detail"),
         NoLocalNetworkException("local detail"),
         NoInternetConnectionException("internet detail"),
         NetworkTimeoutException("timeout detail", cause),
         ServerUnreachableException("server detail", cause),
         HttpRequestException(409, "http detail", cause),
         NetworkRequestException("io detail", cause),
      )
      failures.forEach { failure ->
         assertSame(failure, mapper.map(failure))
         assertTrue(IOException::class.java.isAssignableFrom(failure.javaClass))
      }
      assertEquals(409, (failures[5] as HttpRequestException).code)
      assertSame(cause, failures[5].cause)
   }

   @Test fun cancellation_isRethrownUnchanged() {
      val cancellation = CancellationException("cancel request")
      assertSame(cancellation, assertThrows(CancellationException::class.java) {
         mapper.map(cancellation)
      })
   }

   @Test fun socketTimeout_preservesCauseAndTechnicalDetails() {
      val cause = SocketTimeoutException("Read timed out at api.example")
      val mapped = mapper.map(cause)
      assertTrue(mapped is NetworkTimeoutException)
      assertEquals("Network timeout", mapped.message)
      assertSame(cause, mapped.cause)
      assertEquals("Read timed out at api.example", mapped.cause?.message)
   }

   @Test fun connectionAndDnsFailures_preserveCause() {
      listOf(ConnectException("connection refused"), UnknownHostException("api.example")).forEach { cause ->
         val mapped = mapper.map(cause)
         assertTrue(mapped is ServerUnreachableException)
         assertEquals("Server unreachable", mapped.message)
         assertSame(cause, mapped.cause)
      }
   }

   @Test fun httpFailures_preserveStatusCodeAndCause() {
      listOf(400, 401, 403, 404, 409, 429, 500, 503, 599, 418).forEach { code ->
         val cause = HttpException(Response.error<Unit>(code, "server detail".toResponseBody()))
         val mapped = mapper.map(cause) as HttpRequestException
         assertEquals(code, mapped.code)
         assertEquals("HTTP $code", mapped.message)
         assertSame(cause, mapped.cause)
      }
   }

   @Test fun ioFailure_preservesCause() {
      val cause = IOException("connection reset")
      val mapped = mapper.map(cause)
      assertTrue(mapped is NetworkRequestException)
      assertEquals("Network request failed", mapped.message)
      assertSame(cause, mapped.cause)
   }

   @Test fun okhttp551CallTimeoutSignature_isClassifiedWithAndWithoutCause() {
      listOf(null, IOException("Socket closed")).forEach { original ->
         val cause = InterruptedIOException("timeout")
         if (original != null) cause.initCause(original)
         val mapped = mapper.map(cause)
         assertTrue(mapped is NetworkTimeoutException)
         assertSame(cause, mapped.cause)
         assertSame(original, mapped.cause?.cause)
      }
   }

   @Test fun unrelatedInterruptions_areNotTimeouts() {
      listOf(
         InterruptedIOException(),
         InterruptedIOException("interrupted"),
         InterruptedIOException("executor rejected"),
         IOException("timeout"),
         object : InterruptedIOException("timeout") {},
      ).forEach { cause ->
         val mapped = mapper.map(cause)
         assertTrue(mapped is NetworkRequestException)
         assertSame(cause, mapped.cause)
      }
   }

   @Test fun serializationAndUnrelatedFailures_areUnchanged() {
      listOf(
         SerializationException("invalid JSON"),
         IllegalArgumentException("invalid domain input"),
         IllegalStateException("invalid state"),
      ).forEach { failure -> assertSame(failure, mapper.map(failure)) }
   }

   @Test fun actualOkHttpCallTimeout_matchesTheVersionSpecificSignature() {
      // Die installierte OkHttp-Version lässt sich mit einem Interceptor
      // ohne realen Server oder Socket prüfen.
      // Der Call-Timeout bricht den Aufruf ab. Das Abbruchsignal gibt
      // den wartenden Interceptor frei.
      val cancelled = CountDownLatch(1)
      val client = OkHttpClient.Builder()
         .callTimeout(100, TimeUnit.MILLISECONDS)
         .eventListener(object : EventListener() {
            override fun canceled(call: Call) { cancelled.countDown() }
         })
         .addInterceptor {
            check(cancelled.await(5, TimeUnit.SECONDS)) { "Call timeout did not cancel the call" }
            throw IOException("Canceled")
         }
         .build()
      try {
         val failure = assertThrows(IOException::class.java) {
            client.newCall(Request.Builder().url("http://localhost/").build()).execute().close()
         }
         assertEquals(InterruptedIOException::class.java, failure.javaClass)
         assertEquals("timeout", failure.message)
         assertTrue(mapper.map(failure) is NetworkTimeoutException)
      }
      finally {
         client.dispatcher.executorService.shutdownNow()
         client.connectionPool.evictAll()
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Reine JVM-Tests prüfen Klassifikation, Identität, HTTP-Status und Ursachen
 *   unabhängig von Android und von lokalisierten Benutzertexten.
 * - Der echte OkHttp-Aufruf sichert zusätzlich den versionsabhängigen
 *   Call-Timeout-Vertrag ab, ohne einen externen Server zu benötigen.
 * - Gegenbeispiele verhindern, dass jede Unterbrechung als Timeout gilt.
 */
