package de.rogallab.mobile.validation.ui.news

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.HttpRequestException
import de.rogallab.mobile.shared.data.network.NetworkTimeoutException
import de.rogallab.mobile.shared.data.network.NoInternetConnectionException
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeNewsReadModel
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.news.NewsIntent
import de.rogallab.mobile.ui.news.NewsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

// Real Android resources resolve the messages in both languages.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NewsNetworkErrorTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()

   @Test @Config(qualifiers = "de")
   fun failures_areLocalizedInGerman_andSearchCanBeRepeated() =
      runTest(dispatcherRule.testDispatcher) { checkFailures() }

   @Test @Config(qualifiers = "en")
   fun failures_areLocalizedInEnglish_andSearchCanBeRepeated() =
      runTest(dispatcherRule.testDispatcher) { checkFailures() }

   private suspend fun kotlinx.coroutines.test.TestScope.checkFailures() {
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
         val readModel = FakeNewsReadModel().apply { searchResult = Result.failure(failure) }
         val viewModel = NewsViewModel(readModel, strings, EffectDelegate())
         val store = ViewModelStore().also { it.put("news", viewModel) }
         try {
            viewModel.onIntent(NewsIntent.SearchTextChanged("kotlin"))
            viewModel.onIntent(NewsIntent.Search)
            advanceUntilIdle()

            // The UiState shows the local text, never the technical detail.
            val message = viewModel.stateFlow.value.loadFailure
            assertEquals(strings.getString(resource), message)
            assertFalse(message!!.contains(requireNotNull(failure.message)))
            assertFalse(viewModel.stateFlow.value.isLoading)
            val logs = ShadowLog.getLogsForTag("<-NewsViewModel").filter { it.type == Log.ERROR }
            assertEquals(1, logs.size)
            assertSame(failure, logs.single().throwable)

            // After a failure the user can search again.
            val article = Article(url = "https://example.test/a", title = "News")
            readModel.searchResult = Result.success(listOf(article))
            viewModel.onIntent(NewsIntent.Search)
            advanceUntilIdle()
            assertEquals(listOf(article), viewModel.stateFlow.value.articles)
            assertNull(viewModel.stateFlow.value.loadFailure)
         }
         finally {
            store.clear()
         }
      }
   }
}
