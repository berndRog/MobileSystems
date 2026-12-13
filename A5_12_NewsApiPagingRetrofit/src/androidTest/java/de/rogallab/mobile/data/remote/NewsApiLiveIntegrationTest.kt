package de.rogallab.mobile.data.remote

import android.app.Application
import android.os.Bundle
import androidx.paging.PagingSource
import de.rogallab.mobile.data.readmodels.NewsPagingSource
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import de.rogallab.mobile.BuildConfig
import de.rogallab.mobile.Globals
import de.rogallab.mobile.MainApplication
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.data.network.ApiKeyInterceptor
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.domain.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.ConnectionChecker
import de.rogallab.mobile.shared.data.network.ConnectionInterceptor
import de.rogallab.mobile.shared.data.network.ConnectionPolicy
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.data.network.NoInternetConnectionException
import de.rogallab.mobile.shared.data.network.NoNetworkConnectionException
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.network.userMessageOr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import retrofit2.HttpException
import retrofit2.Retrofit

@LargeTest
@RunWith(AndroidJUnit4::class)
class NewsApiLiveIntegrationTest {
   private var receivedStatus: Int? = null
   private var headerMatches = false
   private var credentialInUrl = false
   private var requestedPageSize: String? = null

   @Before fun requireExplicitOptInAndValidatedInternet() {
      assumeTrue(
         "Live NewsAPI tests disabled; pass runNewsApiLiveTests=true explicitly.",
         InstrumentationRegistry.getArguments().getString("runNewsApiLiveTests") == "true",
      )
      assertTrue(
         "The test requires the production MainApplication and its Koin modules.",
         ApplicationProvider.getApplicationContext<Application>() is MainApplication,
      )
      assertEquals(ConnectionPolicy.INTERNET, ConnectionChecker.policyFor(Globals.baseUrl))
      val koin = GlobalContext.get()
      val client = koin.get<OkHttpClient>()
      assertSame(client, koin.get<Retrofit>().callFactory())
      assertTrue(koin.get<INewsReadModel>() is NewsReadModel)
      assertTrue(client.interceptors.first() is ConnectionInterceptor)
      assertEquals(1, client.interceptors.count { it is ApiKeyInterceptor })
      try {
         koin.get<ConnectionChecker>().checkConnection()
      } catch (_: NoNetworkConnectionException) {
         assumeTrue("No active default network; live NewsAPI tests skipped.", false)
      } catch (_: NoInternetConnectionException) {
         assumeTrue("Android has not validated internet access; live NewsAPI tests skipped.", false)
      }
   }

   @Test fun validKey_realResponseIsDeserializedAndMapped() = runBlocking {
      assumeTrue(
         "NEWS_API_KEY is not configured in BuildConfig; authenticated live test skipped.",
         BuildConfig.NEWS_API_KEY.isNotBlank(),
      )
      val result = loadOnce(pagingSource(), label = "configured key")
      val failure = result.exceptionOrNull()
      // Ein konfigurierter, aber abgewiesener Key ist eine fehlende Voraussetzung, kein erfolgreicher Request.
      assumeTrue(
         "Configured NEWS_API_KEY was rejected with HTTP 401; provide a valid key.",
         failure !is HttpRequestException || failure.code != 401,
      )
      assertTrue(
         safeFailure("Expected Result.success", failure),
         result.isSuccess,
      )
      assertEquals(200, receivedStatus)
      assertRequestContract()
      val articles = result.getOrNull().orEmpty()
      // Prüfen, dass Mapping ausgeführt wurde, ohne Anzahlen festzuschreiben oder Überschriften zu verändern.
      assertTrue("No usable articles returned; the live mapping contract was not exercised.", articles.isNotEmpty())
      assertTrue(
         "Every mapped article must have an absolute HTTP(S) URL.",
         articles.all { it.url.toHttpUrlOrNull() != null },
      )
   }

   @Test fun invalidKey_http401RetainsCauseAndResolvesLocalizedMessage() = runBlocking {
      val result = loadOnce(pagingSource(invalidKey = true), label = "invalid key")
      assertTrue("An invalid key must produce Result.failure.", result.isFailure)
      val failure = result.exceptionOrNull()
      assertTrue(safeFailure("Expected HttpRequestException", failure), failure is HttpRequestException)
      val httpFailure = failure as HttpRequestException
      assertEquals(401, receivedStatus)
      assertEquals(401, httpFailure.code)
      assertTrue("The original Retrofit HttpException must be retained.", httpFailure.cause is HttpException)
      assertEquals(401, (httpFailure.cause as HttpException).code())
      assertRequestContract()

      val strings = GlobalContext.get().get<IStringProvider>()
      val message = httpFailure.userMessageOr(strings.getString(R.string.error_news_load), strings)
      assertEquals(strings.getString(SharedR.string.error_http_unauthorized), message)
      assertFalse("The technical exception message must not reach the UI.", message == httpFailure.message)
   }

   private fun pagingSource(invalidKey: Boolean = false): NewsPagingSource {
      val koin = GlobalContext.get()
      val productionClient = koin.get<OkHttpClient>()
      val expectedKey = if (invalidKey) "invalid-newsapi-live-test-key" else BuildConfig.NEWS_API_KEY
      // Live-Requests verwenden echte Zugangsdaten; HTTP-Logging in dieser Testkopie auslassen.
      // Der produktive Singleton und sein gewähltes Logging-Level bleiben unverändert.
      val builder = productionClient.newBuilder().apply {
         interceptors().removeAll { it is HttpLoggingInterceptor }
         networkInterceptors().removeAll { it is HttpLoggingInterceptor }
      }
      if (invalidKey) {
         val index = builder.interceptors().indexOfFirst { it is ApiKeyInterceptor }
         builder.interceptors()[index] = ApiKeyInterceptor(expectedKey)
      }
      // Request-Verhalten und Authentifizierung erhalten; den Umfang der Live-Response begrenzen.
      // Diese Client-Kopie ersetzt keinen Koin-Singleton und verändert Globals.pageSize nicht.
      builder.interceptors().add(1, Interceptor { chain ->
         val url = chain.request().url.newBuilder().setQueryParameter("pageSize", "1").build()
         chain.proceed(chain.request().newBuilder().url(url).build())
      })
      builder.addInterceptor { chain ->
         val request = chain.request()
         // Nur unkritische Fakten erfassen, niemals Header, Zugangsdaten, Bodies oder rohe Exceptions.
         headerMatches = request.header("X-Api-Key") == expectedKey
         credentialInUrl = request.url.toString().contains(expectedKey) ||
            request.url.queryParameterNames.any { it.equals("apiKey", ignoreCase = true) }
         requestedPageSize = request.url.queryParameter("pageSize")
         chain.proceed(request).also { receivedStatus = it.code }
      }
      val retrofit = koin.get<Retrofit>().newBuilder().client(builder.build()).build()
      return NewsPagingSource(
         retrofit.create(INewsWebservice::class.java),
         "Android",
         koin.get<NetworkExceptionMapper>(),
      )
   }

   private suspend fun loadOnce(source: NewsPagingSource, label: String): Result<List<Article>> {
      val result = try {
         when (val load = source.load(PagingSource.LoadParams.Refresh(null, Globals.pageSize, false))) {
            is PagingSource.LoadResult.Page -> Result.success(load.data)
            is PagingSource.LoadResult.Error -> Result.failure(load.throwable)
            is PagingSource.LoadResult.Invalid -> error("Unexpected invalid PagingSource")
         }
      } catch (cancelled: CancellationException) {
         throw cancelled
      } catch (failure: Throwable) {
         // Keine rohen Exceptions an die JUnit-Ausgabe anhängen: Externe Details können sensibel sein.
         throw AssertionError(safeFailure("PagingSource unexpectedly threw", failure))
      }
      InstrumentationRegistry.getInstrumentation().sendStatus(0, Bundle().apply {
         putString("stream", "NewsAPI live ($label): HTTP ${receivedStatus ?: "not received"}\n")
      })
      return result
   }

   private fun assertRequestContract() {
      assertTrue("The expected API key must be sent in X-Api-Key.", headerMatches)
      assertFalse("API keys must never be sent in the request URL.", credentialInUrl)
      assertEquals("1", requestedPageSize)
   }

   private fun safeFailure(prefix: String, failure: Throwable?): String =
      "$prefix; HTTP ${receivedStatus ?: "not received"}; type=${failure?.javaClass?.simpleName ?: "none"}"
}

/*
 * Didaktik und Lernziele
 *
 * - Unit-Tests prüfen einzelne Regeln mit Fakes. Lokale Netzwerkintegrationstests
 *   prüfen Retrofit und JSON gegen kontrollierte Antworten ohne externen Dienst.
 *   Dieser Live-Test prüft dagegen den tatsächlich verfügbaren NewsAPI-Vertrag.
 * - MainApplication startet die echten Koin-Module einschließlich networkModule.
 *   Die Client-Kopien behalten ConnectionChecker, ConnectionInterceptor, Header-
 *   Authentifizierung und Timeouts sowie den Kotlinx-Converter bei. HTTP-Logging
 *   wird ausschließlich aus diesen Kopien entfernt, unabhängig von der App-Einstellung.
 *   Artikelmenge und beim Negativtest der Authentifizierungsschlüssel werden
 *   lokal geändert. Die produktiven Singletons bleiben unverändert.
 * - ConnectionPolicy.INTERNET verlangt ein aktives, von Android validiertes
 *   Standardnetzwerk; dies garantiert noch keine Erreichbarkeit der NewsAPI.
 * - Ein externer REST-Dienst benötigt gültige Zugangsdaten und freies Kontingent.
 *   Deshalb erfolgt die Ausführung ausschließlich mit explizitem Opt-in.
 * - Ohne Netzwerk oder konfigurierten/gültigen Schlüssel wird begründet
 *   übersprungen. Der Negativtest benötigt keinen gültigen produktiven Schlüssel.
 *   Andere HTTP-Fehler (auch 429), Transport- und JSON-Fehler schlagen fehl.
 * - Zwei Testfälle stellen je einen Aufruf mit pageSize=1 ohne eigene Retry-Schleife.
 *   Headlines und konkrete Ergebnisanzahlen sind keine stabilen Testdaten.
 * - Nur HTTP-Status und Fehlertyp werden berichtet. Schlüssel und Serverbodies
 *   gehören weder in Logcat noch in Testprotokolle. Technische Fehler werden
 *   zentral klassifiziert und erst an der UI-Grenze lokalisiert.
 */
