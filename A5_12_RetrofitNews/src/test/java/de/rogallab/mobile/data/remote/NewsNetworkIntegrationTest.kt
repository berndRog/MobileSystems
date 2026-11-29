package de.rogallab.mobile.data.remote

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.mapping.toDomainOrNull
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.data.remote.network.ApiKeyInterceptor
import de.rogallab.mobile.data.repositories.NewsRepository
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
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Retrofit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NewsNetworkIntegrationTest {
   // Only synthetic credentials are used; no BuildConfig key or live API is accessed.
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

   @After fun tearDown() {
      client.dispatcher.executorService.shutdownNow()
      client.connectionPool.evictAll()
      app.close()
   }

   // Add a terminal test interceptor AFTER the real logging interceptor.
   // This test-only client copy exercises Retrofit and logging without opening a socket.
   private fun service(code: Int = 200, body: String = """{"status":"ok","articles":[]}"""): INewsWebservice {
      val testClient = client.newBuilder().apply {
         // Capture output with the same logger type, configured level, and chain position.
         interceptors()[interceptors().indexOf(logger)] = HttpLoggingInterceptor { logs += it }
            .apply { level = logger.level }
      }.addInterceptor { chain ->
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
      assertEquals(HttpLoggingInterceptor.Level.BASIC, logger.level)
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
      val article = dto.articles.single().toDomainOrNull()!!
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
      assertNotNull(dto.articles[0].toDomainOrNull())
      assertNull(dto.articles[1].toDomainOrNull())
      val defaults = json.decodeFromString<NewsResponseDto>("""{"status":null,"articles":null}""")
      assertEquals("", defaults.status)
      assertTrue(defaults.articles.isEmpty())
   }

   @Test fun apiErrorJson_preservesApiSpecificFieldsWithoutChangingNetworkTypes() {
      val dto = json.decodeFromString<NewsResponseDto>("""{
         "status":"error","code":"apiKeyMissing","message":"authentication required"
      }""")
      assertEquals("error", dto.status)
      assertEquals("apiKeyMissing", dto.code)
      assertEquals("authentication required", dto.message)
      assertTrue(dto.articles.isEmpty())
   }

   @Test fun malformedJson_isRejected() {
      assertThrows(SerializationException::class.java) {
         json.decodeFromString<NewsResponseDto>("""{"articles":[""")
      }
   }

   @Test fun retrofitUsesSharedConverterAndHeaderKey_withoutLoggingTheCredential() = runTest {
      val repository = NewsRepository(service(body = """{
         "status":"ok","articles":[{"url":"https://example.test/story","title":"News"}]
      }"""), app.koin.get())
      assertEquals("News", repository.search("kotlin").getOrThrow().single().title)
      assertEquals(credential, captured!!.header("X-Api-Key"))
      assertEquals("kotlin", captured!!.url.queryParameter("q"))
      assertNull(captured!!.url.queryParameter("apiKey"))
      assertFalse(captured!!.url.toString().contains(credential))
      assertTrue(logs.isNotEmpty())
      assertTrue(logs.none { it.contains(credential) || it.contains("X-Api-Key", ignoreCase = true) })
   }

   @Test fun http401And429Bodies_areClassifiedBeforeDtoConversion() = runTest {
      for (code in listOf(401, 429, 503)) {
         val repository = NewsRepository(service(code, """{
            "status":"error","code":"fixture","message":"remote technical detail"
         }"""), app.koin.get())
         val failure = repository.search("kotlin").exceptionOrNull() as HttpRequestException
         assertEquals(code, failure.code)
         assertTrue(failure.cause is retrofit2.HttpException)
      }
   }

   @Test fun invalidSuccessJson_remainsASerializationFailure() = runTest {
      val failure = NewsRepository(service(body = """{"articles":["""), app.koin.get())
         .search("kotlin").exceptionOrNull()
      assertTrue(failure is SerializationException)
      assertFalse(failure is NetworkException)
   }

   @Test fun emptyKey_sendsNoCredential_andReleaseDisablesLogging() = runTest {
      val release = koinApplication {
         androidContext(ApplicationProvider.getApplicationContext<Application>())
         modules(networkModule(Globals.baseUrl, isDebug = false,
            connectionPolicy = ConnectionPolicy.NONE,
            additionalInterceptors = listOf(ApiKeyInterceptor(""))))
      }
      val releaseClient = release.koin.get<OkHttpClient>()
      try {
         val releaseLogger = release.koin.get<HttpLoggingInterceptor>()
         val testClient = releaseClient.newBuilder().apply {
            interceptors()[interceptors().indexOf(releaseLogger)] = HttpLoggingInterceptor { logs += it }
               .apply { level = releaseLogger.level }
         }.addInterceptor { chain ->
            captured = chain.request()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
               .code(401).message("fixture").body("""{"status":"error"}""".toResponseBody()).build()
         }.build()
         val web = release.koin.get<Retrofit>().newBuilder().client(testClient).build()
            .create(INewsWebservice::class.java)
         val failure = NewsRepository(web, release.koin.get()).search("kotlin").exceptionOrNull()
         assertEquals(401, (failure as HttpRequestException).code)
         assertNull(captured!!.header("X-Api-Key"))
         assertEquals(HttpLoggingInterceptor.Level.NONE, releaseLogger.level)
         assertTrue(logs.isEmpty())
      } finally {
         releaseClient.dispatcher.executorService.shutdownNow()
         releaseClient.connectionPool.evictAll()
         release.close()
      }
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Tests verwenden dieselbe Json-Instanz und Retrofit-Konfiguration wie Shared.
 * - Ein terminaler Test-Interceptor ersetzt die HTTP-Gegenstelle; echte Schlüssel
 *   und ein erreichbarer NewsAPI-Dienst werden nicht benötigt.
 * - BASIC protokolliert URLs. Der API-Key bleibt deshalb ausschließlich im Header.
 */
