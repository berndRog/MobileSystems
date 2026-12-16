package de.rogallab.mobile.validation.ui.news

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.R as SharedR
import de.rogallab.mobile.shared.data.network.*
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeNewsReadModel
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.news.NewsViewModel
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NewsNetworkErrorTest {
   @get:Rule val dispatcherRule = MainDispatcherRule()

   @Test @Config(qualifiers = "de") fun pagingErrors_useGermanResources() = checkMessages()
   @Test @Config(qualifiers = "en") fun pagingErrors_useEnglishResources() = checkMessages()

   private fun checkMessages() {
      val strings = StringProvider(ApplicationProvider.getApplicationContext<Context>())
      val vm = NewsViewModel(FakeNewsReadModel(), strings, EffectDelegate())
      val cases = listOf(
         NetworkTimeoutException("technical timeout") to SharedR.string.error_network_timeout,
         NoInternetConnectionException("technical internet") to SharedR.string.error_no_internet_connection,
         HttpRequestException(401, "technical authentication") to SharedR.string.error_http_unauthorized,
         HttpRequestException(429, "technical limit") to SharedR.string.error_http_too_many_requests,
         HttpRequestException(503, "technical server") to SharedR.string.error_http_server,
         IllegalStateException("technical JSON") to R.string.error_news_load,
      )
      for ((failure, resource) in cases) {
         assertEquals(strings.getString(resource), vm.loadErrorMessage(failure))
         assertFalse(vm.loadErrorMessage(failure).contains(requireNotNull(failure.message)))
      }
      assertEquals(strings.getString(SharedR.string.error_http_request, 418),
         vm.loadErrorMessage(HttpRequestException(418, "technical HTTP")))
   }

   @Test fun cancellation_isNeverDisplayed() {
      val vm = NewsViewModel(FakeNewsReadModel(),
         StringProvider(ApplicationProvider.getApplicationContext<Context>()), EffectDelegate())
      val cancelled = CancellationException("cancelled")
      try {
         vm.loadErrorMessage(cancelled)
         fail("Cancellation must propagate")
      }
      catch (actual: CancellationException) {
         assertSame(cancelled, actual)
      }
   }
}
