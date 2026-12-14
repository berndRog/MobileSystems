package de.rogallab.mobile.data.remote

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.mapping.toArticleOrNull
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.shared.data.network.*
import de.rogallab.mobile.shared.di.networkModule
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import java.util.logging.Handler
import java.util.logging.LogRecord
import java.util.logging.Logger
import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import retrofit2.Retrofit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NewsNetworkIntegrationTest {
   // Der Test verwendet synthetische Zugangsdaten
   // und eine kontrollierte HTTP-Response.
   private val credential = "fixture-not-a-real-api-key"
   private val app = koinApplication {
      androidContext(ApplicationProvider.getApplicationContext<Application>())
      modules(networkModule(
         baseUrl = Globals.baseUrl,
         isDebug = true,
         connectionPolicy = ConnectionPolicy.NONE,
         additionalInterceptors = listOf(ApiKeyInterceptor(credential)),
      ))
   }
   private val json = app.koin.get<Json>()
   private val client = app.koin.get<OkHttpClient>()
   private val logger = app.koin.get<HttpLoggingInterceptor>()
   private val logs = mutableListOf<String>()
   private var captured: Request? = null
   private val platformLogger = Logger.getLogger(OkHttpClient::class.java.name)
   private val logCapture = object : Handler() {
      override fun publish(record: LogRecord) { logs += record.message }
      override fun flush() = Unit
      override fun close() = Unit
   }

   @Before fun capturePlatformLogs() {
      // Die Prüfung verwendet den konfigurierten Logging-Interceptor mit dessen
      // Maskierungsregeln.
      platformLogger.addHandler(logCapture)
      ShadowLog.clear()
   }

   private fun httpLogs(): List<String> =
      logs + ShadowLog.getLogsForTag("OkHttp").map { it.msg }

   @After fun tearDown() {
      platformLogger.removeHandler(logCapture)
      ShadowLog.clear()
      client.dispatcher.executorService.shutdownNow()
      client.connectionPool.evictAll()
      app.close()
   }

   // Der Test-Interceptor wird hinter dem produktiven
   // Logging-Interceptor eingefügt.
   // Die Client-Kopie prüft Retrofit und Logging ohne Netzwerkverbindung.
   private fun service(code: Int = 200, body: String = """{"status":"ok","articles":[]}"""): INewsWebservice {
      val testClient = client.newBuilder().addInterceptor { chain ->
         captured = chain.request()
         Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
            .code(code).message("fixture")
            .body(body.toResponseBody()).build()
      }.build()
      return app.koin.get<Retrofit>().newBuilder().client(testClient).build()
         .create(INewsWebservice::class.java)
   }

   @Test fun sharedModule_reusesSingletonsAndOrdersProjectInterceptors() {
      assertSame(client, app.koin.get<OkHttpClient>())
      assertSame(client, app.koin.get<Retrofit>().callFactory())
      assertSame(json, app.koin.get<Json>())
      assertTrue(client.interceptors[0] is ConnectionInterceptor)
      assertTrue(client.interceptors[1] is ApiKeyInterceptor)
      assertSame(logger, client.interceptors[2])
      assertEquals(ConnectionPolicy.INTERNET, ConnectionChecker.policyFor(Globals.baseUrl))
   }

   @Test fun representativeJson_preservesNestedFieldsTimestampAndMapping() {
      val dto = json.decodeFromString<NewsResponseDto>("""{
         "status":"ok","totalResults":1,"futureField":true,
         "articles":[{"source":{"id":null,"name":" Example ","future":1},
           "author":" Ada ","title":" Kotlin ","url":" https://example.test/story ",
           "urlToImage":"https://example.test/image","publishedAt":"2026-11-29T09:15:00Z",
           "extra":{"ignored":true}}]
      }""")
      assertEquals(1, dto.totalResults)
      val article = dto.articles.single().toArticleOrNull()!!
      assertEquals("https://example.test/story", article.url)
      assertEquals("Example", article.sourceName)
      assertEquals("Ada", article.author)
      assertEquals("2026-11-29T09:15:00Z", article.publishedAt)
      assertEquals("https://example.test/image", article.imageUrl)
      assertNull(article.content)
   }

   @Test fun missingNullableFieldsAndExplicitNulls_keepExistingDefaults() {
      val dto = json.decodeFromString<NewsResponseDto>("""{
         "status":"ok","articles":[{"url":"https://example.test/a"},{"source":null,"author":null}]
      }""")
      assertNull(dto.articles[0].source)
      assertNull(dto.articles[0].publishedAt)
      assertNotNull(dto.articles[0].toArticleOrNull())
      assertNull(dto.articles[1].toArticleOrNull())
      val defaults = json.decodeFromString<NewsResponseDto>("""{"status":null,"articles":null}""")
      assertEquals("", defaults.status)
      assertTrue(defaults.articles.isEmpty())
   }

//   @Test fun apiErrorJson_preservesApiSpecificFieldsWithoutChangingNetworkTypes() {
//      val dto = json.decodeFromString<NewsResponseDto>("""{
//         "status":"error","code":"apiKeyMissing","message":"authentication required"
//      }""")
//      assertEquals("error", dto.status)
//      assertEquals("apiKeyMissing", dto.code)
//      assertEquals("authentication required", dto.message)
//      assertTrue(dto.articles.isEmpty())
//   }

   @Test fun malformedJson_isRejected() {
      assertThrows(SerializationException::class.java) {
         json.decodeFromString<NewsResponseDto>("""{"articles":[""")
      }
   }

   @Test fun retrofitUsesSharedConverterAndHeaderKey_atEveryLoggingLevel() = runTest {
      val configuredLevel = logger.level
      try {
         for (level in HttpLoggingInterceptor.Level.entries) {
            // Die Prüfung deckt Deserialisierung und Authentifizierung
            // bei verschiedenen Logging-Stufen ab.
            logger.level = level
            val readModel = NewsReadModel(service(body = """{
               "status":"ok","articles":[{"url":"https://example.test/story","title":"News"}]
            }"""), app.koin.get())
            assertEquals("News", readModel.search("kotlin").getOrThrow().single().title)
            // Der kontrollierte Request prüft den Header getrennt von der URL.
            assertEquals(credential, captured!!.header("X-Api-Key"))
            assertEquals("kotlin", captured!!.url.queryParameter("q"))
            assertEquals("de", captured!!.url.queryParameter("language"))
            assertNull(captured!!.url.queryParameter("apiKey"))
            assertFalse(captured!!.url.toString().contains(credential))
         }
      }
      finally {
         logger.level = configuredLevel
      }
   }

   @Test fun headerLogging_masksSensitiveRequestAndResponseHeaders() {
      val configuredLevel = logger.level
      try {
         for (level in listOf(HttpLoggingInterceptor.Level.HEADERS, HttpLoggingInterceptor.Level.BODY)) {
            // Die für den Test benötigte Logging-Stufe wird
            // ausdrücklich gesetzt.
            logger.level = level
            logs.clear()
            ShadowLog.clear()
            assertSensitiveHeadersAreMasked()
         }
      }
      finally {
         logger.level = configuredLevel
      }
   }

   private fun assertSensitiveHeadersAreMasked() {
      val authorization = "Bearer fixture-authorization"
      val cookie = "session=fixture-cookie"
      val responseCookie = "session=fixture-response-cookie"
      val testClient = client.newBuilder().apply {
         // Die Test-Header liegen vor dem Aufruf des Logging-Interceptors vor.
         interceptors().add(interceptors().indexOf(logger), okhttp3.Interceptor { chain ->
            chain.proceed(chain.request().newBuilder()
               .header("Authorization", authorization)
               .header("Cookie", cookie)
               .build())
         })
      }.addInterceptor { chain ->
         captured = chain.request()
         Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
            .code(200).message("fixture")
            .header("Set-Cookie", responseCookie)
            .body("""{"status":"ok"}""".toResponseBody()).build()
      }.build()

      testClient.newCall(Request.Builder().url(Globals.baseUrl).build()).execute().use { response ->
         assertEquals(responseCookie, response.header("Set-Cookie"))
      }
      assertEquals(authorization, captured!!.header("Authorization"))
      assertEquals(cookie, captured!!.header("Cookie"))
      assertEquals(credential, captured!!.header("X-Api-Key"))

      val output = httpLogs()
      for (secret in listOf(authorization, cookie, responseCookie, credential)) {
         assertTrue(output.none { it.contains(secret) })
      }
      for (header in listOf("Authorization", "Cookie", "Set-Cookie", "X-Api-Key")) {
         assertTrue(output.any { it.startsWith("$header:", ignoreCase = true) })
      }
   }

   @Test fun http401And429Bodies_areClassifiedBeforeDtoConversion() = runTest {
      for (code in listOf(401, 429, 503)) {
         val readModel = NewsReadModel(service(code, """{
            "status":"error","code":"fixture","message":"remote technical detail"
         }"""), app.koin.get())
         val failure = readModel.search("kotlin").exceptionOrNull() as HttpRequestException
         assertEquals(code, failure.code)
         assertTrue(failure.cause is retrofit2.HttpException)
      }
   }

   @Test fun invalidSuccessJson_remainsASerializationFailure() = runTest {
      val failure = NewsReadModel(service(body = """{"articles":["""), app.koin.get())
         .search("kotlin").exceptionOrNull()
      assertTrue(failure is SerializationException)
      assertFalse(failure is NetworkException)
   }

   @Test fun emptyKey_sendsNoCredential_atEveryLoggingLevel() = runTest {
      val release = koinApplication {
         androidContext(ApplicationProvider.getApplicationContext<Application>())
         modules(networkModule(Globals.baseUrl, isDebug = false,
            connectionPolicy = ConnectionPolicy.NONE,
            additionalInterceptors = listOf(ApiKeyInterceptor(""))))
      }
      val releaseClient = release.koin.get<OkHttpClient>()
      try {
         val releaseLogger = release.koin.get<HttpLoggingInterceptor>()
         val configuredLevel = releaseLogger.level
         try {
            for (level in HttpLoggingInterceptor.Level.entries) {
               releaseLogger.level = level
               val testClient = releaseClient.newBuilder().addInterceptor { chain ->
                  captured = chain.request()
                  Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                     .code(401).message("fixture").body("""{"status":"error"}""".toResponseBody()).build()
               }.build()
               val web = release.koin.get<Retrofit>().newBuilder().client(testClient).build()
                  .create(INewsWebservice::class.java)
               val failure = NewsReadModel(web, release.koin.get()).search("kotlin").exceptionOrNull()
               assertEquals(401, (failure as HttpRequestException).code)
               assertNull(captured!!.header("X-Api-Key"))
            }
         }
         finally {
            releaseLogger.level = configuredLevel
         }
      }
      finally {
         releaseClient.dispatcher.executorService.shutdownNow()
         releaseClient.connectionPool.evictAll()
         release.close()
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Tests verwenden dieselbe Json-Instanz
 *    und Retrofit-Konfiguration wie Shared.
 * - Ein terminaler Test-Interceptor ersetzt die HTTP-Gegenstelle; echte
 *     Schlüssel und ein erreichbarer NewsAPI-Dienst werden nicht benötigt.
 * - Fachliche Tests prüfen Konvertierung und Authentifizierung bei allen
 *     Logging-Stufen, ohne eine bestimmte Anwendungseinstellung vorauszusetzen.
 * - Der getrennte Test zur Header-Maskierung setzt HEADERS und BODY
 *     ausdrücklich selbst. Die Maskierung des konfigurierten Loggers
 *     muss bei beiden Stufen wirken; die tatsächliche Anfrage behält
 *     den richtigen API-Key. Jede Teständerung der Logging-Stufe wird
 *     anschließend zurückgesetzt.
 */
