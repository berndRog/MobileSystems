package de.rogallab.mobile.shared.di

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.shared.data.network.ApiKeyInterceptor
import de.rogallab.mobile.shared.data.network.ConnectionPolicy
import de.rogallab.mobile.shared.domain.utilities.Alog
import java.util.logging.Handler
import java.util.logging.LogRecord
import java.util.logging.Logger
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import retrofit2.Retrofit
import retrofit2.http.GET

// MockWebServer receives the requests of the shared client.
// The tests check only what a server or the log can observe.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NetworkModuleTest {
   private val _server = MockWebServer()
   private val _apps = mutableListOf<KoinApplication>()

   // OkHttp writes its log either to java.util.logging or to Logcat.
   private val _logs = mutableListOf<String>()
   private val _platformLogger = Logger.getLogger(OkHttpClient::class.java.name)
   private val _logCapture = object : Handler() {
      override fun publish(record: LogRecord) { _logs += record.message }
      override fun flush() = Unit
      override fun close() = Unit
   }

   @Serializable
   private data class Probe(val name: String = "")

   private interface ProbeWebservice {
      @GET("probe")
      suspend fun probe(): Probe
   }

   @Before fun setUp() {
      Alog.set(useAndroidLog = false)
      _server.start()
      _platformLogger.addHandler(_logCapture)
      ShadowLog.clear()
   }

   @After fun tearDown() {
      _apps.forEach { it.close() }
      _platformLogger.removeHandler(_logCapture)
      _server.close()
      Alog.reset()
   }

   private fun koin(
      interceptors: List<Interceptor> = emptyList(),
      vararg overrides: Module,
   ) = koinApplication {
      allowOverride(true)
      androidContext(ApplicationProvider.getApplicationContext<Application>())
      modules(
         networkModule(
            baseUrl = _server.url("/").toString(),
            isDebug = false,
            connectionPolicy = ConnectionPolicy.NONE,
            additionalInterceptors = interceptors,
         ),
         *overrides,
      )
   }.also { _apps += it }.koin

   private fun httpLogs(): List<String> =
      _logs + ShadowLog.getLogsForTag("OkHttp").map { it.msg }

   @Test fun retrofit_usesTheOkHttpClientFromKoin() {
      val koin = koin()

      assertSame(koin.get<OkHttpClient>(), koin.get<Retrofit>().callFactory())
   }

   @Test fun retrofit_usesTheJsonFromKoin() = runTest {
      // A strict Json replaces the shared one. Retrofit must then reject
      // the unknown field that the shared Json would ignore.
      val strictJson = Json { ignoreUnknownKeys = false }
      val koin = koin(overrides = arrayOf(module { single<Json> { strictJson } }))
      val webservice = koin.get<Retrofit>().create(ProbeWebservice::class.java)
      _server.enqueue(MockResponse(body = """{"name":"probe","unknown":1}"""))

      val failure = runCatching { webservice.probe() }.exceptionOrNull()

      assertTrue(failure is SerializationException)
   }

   @Test fun sharedJson_readsUnknownAndNullFields() = runTest {
      val webservice = koin().get<Retrofit>().create(ProbeWebservice::class.java)
      _server.enqueue(MockResponse(body = """{"name":null,"unknown":1}"""))

      assertEquals(Probe(name = ""), webservice.probe())
   }

   @Test fun sensitiveHeaders_areMaskedInTheLog_andSentUnchanged() {
      val secrets = mapOf(
         "Authorization" to "Bearer fixture-authorization",
         "Cookie" to "session=fixture-cookie",
         "X-Api-Key" to "fixture-api-key",
      )
      val responseCookie = "session=fixture-response-cookie"
      val koin = koin()
      // The test sets the log level itself. The app setting does not matter.
      koin.get<HttpLoggingInterceptor>().level = HttpLoggingInterceptor.Level.HEADERS
      _server.enqueue(
         MockResponse(code = 200, headers = headersOf("Set-Cookie", responseCookie)),
      )
      val request = Request.Builder()
         .url(_server.url("/headers"))
         .apply { secrets.forEach { (name, value) -> header(name, value) } }
         .build()

      koin.get<OkHttpClient>().newCall(request).execute().use { response ->
         assertEquals(responseCookie, response.header("Set-Cookie"))
      }

      // The server receives the original values.
      val recorded = _server.takeRequest()
      secrets.forEach { (name, value) -> assertEquals(value, recorded.headers[name]) }
      // The log names every header but shows no secret value.
      val output = httpLogs()
      (secrets.keys + "Set-Cookie").forEach { name ->
         assertTrue(name, output.any { it.startsWith("$name:", ignoreCase = true) })
      }
      (secrets.values + responseCookie).forEach { value ->
         assertTrue(value, output.none { it.contains(value) })
      }
   }

   @Test fun apiKeyInterceptor_setsTheHeader() {
      val client = koin(interceptors = listOf(ApiKeyInterceptor("fixture-key")))
         .get<OkHttpClient>()
      _server.enqueue(MockResponse(code = 200))

      client.newCall(Request.Builder().url(_server.url("/key")).build()).execute().close()

      assertEquals("fixture-key", _server.takeRequest().headers["X-Api-Key"])
   }

   @Test fun apiKeyInterceptor_withBlankKey_sendsNoHeader() {
      val client = koin(interceptors = listOf(ApiKeyInterceptor(" ")))
         .get<OkHttpClient>()
      _server.enqueue(MockResponse(code = 200))

      client.newCall(Request.Builder().url(_server.url("/key")).build()).execute().close()

      assertNull(_server.takeRequest().headers["X-Api-Key"])
   }
}
