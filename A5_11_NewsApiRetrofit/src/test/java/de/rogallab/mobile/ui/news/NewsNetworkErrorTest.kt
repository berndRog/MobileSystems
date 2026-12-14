package de.rogallab.mobile.ui.news

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.*
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeNewsReadModel
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NewsNetworkErrorTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()

   @Test @Config(qualifiers = "de")
   fun returnedFailures_areLocalizedOnce_andSearchCanBeRepeated() =
      runTest(dispatcherRule.testDispatcher) { checkFailures(throws = false) }

   @Test @Config(qualifiers = "en")
   fun thrownFailures_followTheSamePresentationContract() =
      runTest(dispatcherRule.testDispatcher) { checkFailures(throws = true) }

   private suspend fun TestScope.checkFailures(throws: Boolean) {
      val strings = StringProvider(ApplicationProvider.getApplicationContext<Context>())
      Alog.set(useAndroidLog = true)
      val cases = listOf(
         NoInternetConnectionException("technical validation") to SharedR.string.error_no_internet_connection,
         NetworkTimeoutException("technical timeout") to SharedR.string.error_network_timeout,
         HttpRequestException(401, "technical authentication") to SharedR.string.error_http_unauthorized,
         HttpRequestException(429, "technical limit") to SharedR.string.error_http_too_many_requests,
         HttpRequestException(503, "technical server") to SharedR.string.error_http_server,
         SerializationException("technical JSON") to R.string.error_news_load,
         IllegalStateException("technical API error") to R.string.error_news_load,
      )
      for ((failure, resource) in cases) {
         ShadowLog.clear()
         val fake = FakeNewsReadModel().apply { searchResult = Result.failure(failure) }
         var thrown: Throwable? = if (throws) failure else null
         val readModel = object : INewsReadModel by fake {
            override suspend fun search(searchText: String, page: Int): Result<List<Article>> {
               thrown?.let { throw it }
               return fake.search(searchText, page)
            }
         }
         val vm = NewsViewModel(readModel, strings, EffectDelegate())
         val store = ViewModelStore().also { it.put("news", vm) }
         try {
            vm.effects.test {
               vm.onIntent(NewsIntent.SearchTextChanged("kotlin"))
               vm.onIntent(NewsIntent.Search)
               advanceUntilIdle()
               val effect = awaitItem() as NewsEffect.ShowError
               assertEquals(strings.getString(resource), effect.message)
               assertFalse(effect.message.contains(requireNotNull(failure.message)))
               assertFalse(vm.stateFlow.value.isLoading)
               expectNoEvents()
               val logs = ShadowLog.getLogsForTag("<-NewsViewModel").filter { it.type == Log.ERROR }
               assertEquals(1, logs.size)
               assertSame(failure, logs.single().throwable)

               // Nach einem Fehler kann der Benutzer Search erneut auslösen.
               thrown = null
               val article = Article(url = "https://example.test/a", title = "News")
               fake.searchResult = Result.success(listOf(article))
               vm.onIntent(NewsIntent.Search)
               advanceUntilIdle()
               assertEquals(listOf(article), vm.stateFlow.value.articles)
               assertFalse(vm.stateFlow.value.isLoading)
               expectNoEvents()
            }
         }
         finally {
            store.clear()
         }
      }
   }

   @Test fun cancellation_whetherThrownOrReturned_emitsAndLogsNoError() =
      runTest(dispatcherRule.testDispatcher) {
         Alog.set(useAndroidLog = true)
         for (throws in listOf(false, true)) {
            ShadowLog.clear()
            val failure = CancellationException("cancelled")
            val readModel = object : INewsReadModel by FakeNewsReadModel() {
               override suspend fun search(searchText: String, page: Int): Result<List<Article>> {
                  if (throws) throw failure
                  return Result.failure(failure)
               }
            }
            val vm = NewsViewModel(readModel,
               StringProvider(ApplicationProvider.getApplicationContext<Context>()),
               EffectDelegate())
            val store = ViewModelStore().also { it.put("news", vm) }
            try {
               vm.effects.test {
                  vm.onIntent(NewsIntent.SearchTextChanged("kotlin"))
                  vm.onIntent(NewsIntent.Search)
                  advanceUntilIdle()
                  expectNoEvents()
               }
               assertTrue(ShadowLog.getLogsForTag("<-NewsViewModel").none { it.type == Log.ERROR })
            }
            finally {
               store.clear()
            }
         }
      }
}
