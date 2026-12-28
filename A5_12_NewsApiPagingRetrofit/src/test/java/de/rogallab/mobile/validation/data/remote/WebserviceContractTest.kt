package de.rogallab.mobile.validation.data.remote

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.paging.PagingSource
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.readmodels.NewsPagingSource
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.ApiKeyInterceptor
import de.rogallab.mobile.shared.data.network.ConnectionPolicy
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.di.networkModule
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// The PagingSource uses the Retrofit and Json setup from Shared.
// MockWebServer records the HTTP requests it sends.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class WebserviceContractTest {
   private val _server = MockWebServer()
   private lateinit var _koin: Koin

   // A synthetic key. The test needs no real NewsAPI access.
   private val _apiKey = "fixture-not-a-real-api-key"

   @Before fun setUp() {
      _server.start()
      _koin = startKoin {
         androidContext(ApplicationProvider.getApplicationContext())
         modules(
            networkModule(
               baseUrl = _server.url("/").toString(),
               isDebug = false,
               connectionPolicy = ConnectionPolicy.NONE,
               additionalInterceptors = listOf(ApiKeyInterceptor(_apiKey)),
            ),
            appModule(),
         )
      }.koin
   }

   @After fun tearDown() {
      stopKoin()
      _server.close()
   }

   // Loads page 2 and returns the page or the classified failure.
   private suspend fun search(
      body: String,
      code: Int = 200,
   ): Result<List<Article>> {
      _server.enqueue(MockResponse(code = code, body = body))
      val source = NewsPagingSource(
         _webservice = _koin.get<INewsWebservice>(),
         _searchText = " kotlin ",
         _exceptionMapper = _koin.get<NetworkExceptionMapper>(),
      )
      val params = PagingSource.LoadParams.Append(
         key = 2,
         loadSize = Globals.pageSize,
         placeholdersEnabled = false,
      )
      return when (val result = source.load(params)) {
         is PagingSource.LoadResult.Page -> Result.success(result.data)
         is PagingSource.LoadResult.Error -> Result.failure(result.throwable)
         is PagingSource.LoadResult.Invalid -> error("Unexpected invalid page")
      }
   }

   @Test fun searchSendsTheQueryAndTheKeyHeader() = runTest {
      search("""{"status":"ok","articles":[]}""").getOrThrow()

      val request = _server.takeRequest()
      val url = request.url
      assertEquals("GET", request.method)
      assertEquals("/v2/everything", url.encodedPath)
      assertEquals("kotlin", url.queryParameter("q"))
      assertEquals("2", url.queryParameter("page"))
      assertEquals(Globals.pageSize.toString(), url.queryParameter("pageSize"))
      assertEquals("publishedAt", url.queryParameter("sortBy"))
      assertEquals(Globals.language, url.queryParameter("language"))
      assertEquals(_apiKey, request.headers["X-Api-Key"])
      // The key travels only in the header.
      assertFalse(url.toString().contains(_apiKey))
   }

   @Test fun responseWithUnknownMissingAndNullFields_isRead() = runTest {
      val result = search("""{
         "status":"ok","totalResults":3,"futureField":true,
         "articles":[
           {"source":{"id":null,"name":" Example ","future":1},
            "author":" Ada ","title":" Kotlin ","url":" https://example.test/story ",
            "urlToImage":"https://example.test/image","publishedAt":"2026-11-29T09:15:00Z",
            "content":null,"extra":{"ignored":true}},
           {"url":"https://example.test/minimal"},
           {"source":null,"author":null,"title":"No URL"}
         ]
      }""")

      val articles = result.getOrThrow()
      // The article without URL is dropped.
      assertEquals(2, articles.size)
      val story = articles[0]
      assertEquals("https://example.test/story", story.url)
      assertEquals("Example", story.sourceName)
      assertEquals("Ada", story.author)
      assertEquals("Kotlin", story.title)
      assertEquals("2026-11-29T09:15:00Z", story.publishedAt)
      assertEquals("https://example.test/image", story.imageUrl)
      assertNull(story.content)
      val minimal = articles[1]
      assertEquals("https://example.test/minimal", minimal.url)
      assertEquals("", minimal.title)
      assertNull(minimal.author)
   }

   @Test fun http401And429_arriveAsHttpRequestExceptionWithStatus() = runTest {
      for (code in listOf(401, 429)) {
         val body = """{"status":"error","code":"fixture","message":"remote detail"}"""

         val failure = search(body, code = code).exceptionOrNull()

         assertTrue(failure is HttpRequestException)
         assertEquals(code, (failure as HttpRequestException).code)
      }
   }

   @Test fun malformedJson_isAFailure() = runTest {
      val result = search("""{"articles":[""")

      assertTrue(result.isFailure)
      assertTrue(result.exceptionOrNull() is SerializationException)
   }
}
