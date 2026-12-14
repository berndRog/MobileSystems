package de.rogallab.mobile.ui.news

import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeNewsReadModel
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class NewsViewModelTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val stringProvider = FakeStringProvider()
   private val article = Article(
      url = "https://example.test/article",
      title = "Kotlin News",
   )

   private fun createViewModel(readModel: FakeNewsReadModel) =
      NewsViewModel(
         _newsReadModel = readModel,
         _stringProvider = stringProvider,
         _effectDelegate = EffectDelegate(),
      )

   @Test
   fun searchFailure_logsOnce_butCancellationDoesNotEmitOrLog() =
      runTest(mainDispatcherRule.testDispatcher) {
         de.rogallab.mobile.shared.domain.utilities.Alog.set(useAndroidLog = true)
         for (cancelled in listOf(false, true)) {
            org.robolectric.shadows.ShadowLog.clear()
            val readModel = FakeNewsReadModel().apply {
               searchResult = Result.failure(if (cancelled)
                  kotlinx.coroutines.CancellationException("cancelled") else IllegalStateException("offline"))
            }
            val vm = createViewModel(readModel)
            val store = androidx.lifecycle.ViewModelStore().also { it.put("news", vm) }
            vm.effects.test {
               vm.onIntent(NewsIntent.SearchTextChanged("kotlin"))
               vm.onIntent(NewsIntent.Search)
               advanceUntilIdle()
               assertEquals(if (cancelled) 0 else 1,
                  org.robolectric.shadows.ShadowLog.getLogsForTag("<-NewsViewModel").count { it.type == android.util.Log.ERROR })
               if (!cancelled) assertEquals(
                  NewsEffect.ShowError(stringProvider.getString(R.string.error_news_load)), awaitItem())
               expectNoEvents()
            }
            store.clear()
         }
      }

   @Test
   fun search_blankText_emitsRequiredErrorWithoutRepositoryCall() =
      runTest(mainDispatcherRule.testDispatcher) {
         val readModel = FakeNewsReadModel()
         val viewModel = createViewModel(readModel)

         viewModel.effects.test {
            viewModel.onIntent(NewsIntent.SearchTextChanged("   "))
            viewModel.onIntent(NewsIntent.Search)
            advanceUntilIdle()

            val effect = awaitItem() as NewsEffect.ShowError
            assertEquals(
               stringProvider.getString(R.string.error_search_required),
               effect.message,
            )
            assertTrue(readModel.searchRequests.isEmpty())
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun search_success_updatesArticlesAndFinishesLoading() =
      runTest(mainDispatcherRule.testDispatcher) {
         val readModel = FakeNewsReadModel().apply {
            searchResult = Result.success(listOf(article))
         }
         val viewModel = createViewModel(readModel)

         viewModel.onIntent(NewsIntent.SearchTextChanged("  kotlin  "))
         viewModel.onIntent(NewsIntent.Search)
         advanceUntilIdle()

         assertEquals(
            FakeNewsReadModel.SearchRequest("kotlin", 1),
            readModel.searchRequests.single(),
         )
         assertEquals(listOf(article), viewModel.stateFlow.value.articles)
         assertFalse(viewModel.stateFlow.value.isLoading)
      }

   @Test
   fun search_failure_emitsLoadErrorAndFinishesLoading() =
      runTest(mainDispatcherRule.testDispatcher) {
         val readModel = FakeNewsReadModel().apply {
            searchResult = Result.failure(IllegalStateException("network failed"))
         }
         val viewModel = createViewModel(readModel)

         viewModel.effects.test {
            viewModel.onIntent(NewsIntent.SearchTextChanged("kotlin"))
            viewModel.onIntent(NewsIntent.Search)
            advanceUntilIdle()

            val effect = awaitItem() as NewsEffect.ShowError
            assertEquals(
               stringProvider.getString(R.string.error_news_load),
               effect.message,
            )
            assertFalse(viewModel.stateFlow.value.isLoading)
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun detail_emitsNavigationEffectWithArticle() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = createViewModel(FakeNewsReadModel())

         viewModel.effects.test {
            viewModel.onIntent(NewsIntent.Detail(article))
            advanceUntilIdle()

            val effect = awaitItem() as NewsEffect.NavigateToArticle
            assertEquals(article, effect.article)
            cancelAndIgnoreRemainingEvents()
         }
      }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Tests prüfen Eingabevalidierung, State-Übergänge und einmalige Effects
 *     unabhängig von Retrofit und Compose.
 *
 * Lernziele:
 *
 * - UDF-Verhalten eines ViewModels mit kontrollierten Coroutines testen.
 * - ReadModel-Aufrufe, Ladezustand und Navigation gemeinsam absichern.
 */
