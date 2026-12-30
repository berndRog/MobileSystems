package de.rogallab.mobile.data.remote

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.paging.PagingSource
import de.rogallab.mobile.data.readmodels.NewsPagingSource
import de.rogallab.mobile.Globals
import de.rogallab.mobile.MainApplication
import de.rogallab.mobile.R
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.ApiKeyInterceptor
import de.rogallab.mobile.shared.data.network.ConnectionChecker
import de.rogallab.mobile.shared.data.network.ConnectionInterceptor
import de.rogallab.mobile.shared.data.network.ConnectionPolicy
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import retrofit2.HttpException
import retrofit2.Retrofit

@RunWith(AndroidJUnit4::class)
class NewsApiIntegrationTest {
   private lateinit var _request: Request

   @Before fun checkProductionBindings() {
      assertTrue(ApplicationProvider.getApplicationContext<Application>() is MainApplication)
      assertEquals(ConnectionPolicy.INTERNET, ConnectionChecker.policyFor(Globals.baseUrl))
      val koin = GlobalContext.get()
      val client = koin.get<OkHttpClient>()
      assertSame(client, koin.get<Retrofit>().callFactory())
      assertTrue(koin.get<INewsReadModel>() is NewsReadModel)
      assertTrue(client.interceptors.first() is ConnectionInterceptor)
      assertEquals(1, client.interceptors.count { it is ApiKeyInterceptor })
   }

   @Test fun successfulResponseIsDeserializedAndMapped() = runBlocking {
      val body = """
         {"status":"ok","totalResults":1,"articles":[
           {"title":"Android news","url":"https://example.test/android"}
         ]}
      """.trimIndent()
      val articles = searchOnce(webservice(200, body)).getOrThrow()
      assertRequestContract()
      assertEquals("Android news", articles.single().title)
      assertTrue(articles.all { it.url.toHttpUrlOrNull() != null })
   }

   @Test fun http401RetainsCauseAndResolvesLocalizedMessage() = runBlocking {
      val body = """{"status":"error","code":"apiKeyInvalid","message":"Unauthorized"}"""
      val result = searchOnce(webservice(401, body))
      assertTrue(result.isFailure)
      val failure = result.exceptionOrNull()
      assertTrue(failure is HttpRequestException)
      val httpFailure = failure as HttpRequestException
      assertEquals(401, httpFailure.code)
      assertTrue(httpFailure.cause is HttpException)
      assertEquals(401, (httpFailure.cause as HttpException).code())
      assertRequestContract()

      val strings = GlobalContext.get().get<IStringProvider>()
      val message = httpFailure.userMessageOr(strings.getString(R.string.error_news_load), strings)
      assertEquals(strings.getString(SharedR.string.error_http_unauthorized), message)
      assertFalse(message == httpFailure.message)
   }

   private fun webservice(
      status: Int,
      body: String,
   ): INewsWebservice {
      val retrofit = GlobalContext.get().get<Retrofit>()
      // Stop after the test header is set. Retrofit still parses the HTTP response.
      val client = OkHttpClient.Builder()
         .addInterceptor(ApiKeyInterceptor(TEST_API_KEY))
         .addInterceptor { chain ->
            val request = chain.request()
            _request = request
            Response.Builder()
               .request(request)
               .protocol(Protocol.HTTP_1_1)
               .code(status)
               .message(if (status == 200) "OK" else "Unauthorized")
               .body(body.toResponseBody("application/json".toMediaType()))
               .build()
         }
         .build()
      return retrofit.newBuilder().client(client).build().create(INewsWebservice::class.java)
   }

   private suspend fun searchOnce(webservice: INewsWebservice): Result<List<Article>> {
      val source = NewsPagingSource(
         _webservice = webservice,
         _searchText = "Android",
         _exceptionMapper = GlobalContext.get().get<NetworkExceptionMapper>(),
      )
      val params = PagingSource.LoadParams.Refresh<Int>(
         key = null,
         loadSize = Globals.pageSize,
         placeholdersEnabled = false,
      )
      return when (val load = source.load(params)) {
         is PagingSource.LoadResult.Page -> Result.success(load.data)
         is PagingSource.LoadResult.Error -> Result.failure(load.throwable)
         is PagingSource.LoadResult.Invalid -> error("Unexpected invalid PagingSource")
      }
   }

   private fun assertRequestContract() {
      assertEquals(TEST_API_KEY, _request.header("X-Api-Key"))
      assertFalse(_request.url.toString().contains(TEST_API_KEY))
      assertFalse(_request.url.queryParameterNames.any { it.equals("apiKey", ignoreCase = true) })
      assertEquals("Android", _request.url.queryParameter("q"))
      assertEquals("1", _request.url.queryParameter("page"))
      assertEquals(Globals.pageSize.toString(), _request.url.queryParameter("pageSize"))
   }

   companion object {
      private const val TEST_API_KEY = "news-api-integration-fixture"
   }
}
