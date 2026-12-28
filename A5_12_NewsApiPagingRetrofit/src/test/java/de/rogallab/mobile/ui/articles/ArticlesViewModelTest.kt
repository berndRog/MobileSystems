package de.rogallab.mobile.ui.articles

import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeArticleRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArticlesViewModelTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _stringProvider = FakeStringProvider()
   private val _article = Article(
      url = "https://example.test/article",
      title = "Kotlin News",
   )

   private fun createViewModel(repository: FakeArticleRepository) =
      ArticlesViewModel(
         _repository = repository,
         _strings = _stringProvider,
         effectDelegate = EffectDelegate(),
      )

   @Test
   fun observeArticles_updatesStateFromRepositoryFlow() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = createViewModel(FakeArticleRepository(listOf(_article)))

         advanceUntilIdle()

         assertEquals(listOf(_article), viewModel.stateFlow.value.articles)
         assertFalse(viewModel.stateFlow.value.isLoading)
      }

   @Test
   fun loadFailure_thenRetry_showsTheArticles() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakeArticleRepository(listOf(_article)).apply {
            observeFailure = IllegalStateException("load failed")
         }
         val viewModel = createViewModel(repository)
         advanceUntilIdle()
         assertEquals(
            _stringProvider.getString(R.string.error_articles_load),
            viewModel.stateFlow.value.loadFailure,
         )
         assertFalse(viewModel.stateFlow.value.isLoading)

         repository.observeFailure = null
         viewModel.onIntent(ArticlesIntent.RetryLoad)
         advanceUntilIdle()

         assertNull(viewModel.stateFlow.value.loadFailure)
         assertEquals(listOf(_article), viewModel.stateFlow.value.articles)
      }

   @Test
   fun requestRemove_asksWithTheTitle_withoutDeleting() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakeArticleRepository(listOf(_article))
         val viewModel = createViewModel(repository)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(ArticlesIntent.RequestRemove(_article.url))
            advanceUntilIdle()

            val effect = awaitItem() as ArticlesEffect.ConfirmRemove
            assertEquals(_article.url, effect.url)
            assertEquals(
               _stringProvider.getString(R.string.confirm_article_delete, _article.title),
               effect.message,
            )
            assertEquals(emptyList<String>(), repository.removedUrls)
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun confirmRemove_successDeletesArticleAndEmitsMessage() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakeArticleRepository(listOf(_article))
         val viewModel = createViewModel(repository)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(ArticlesIntent.ConfirmRemove(_article.url))
            advanceUntilIdle()

            val effect = awaitItem() as ArticlesEffect.ShowMessage
            assertEquals(
               _stringProvider.getString(R.string.message_article_deleted),
               effect.message,
            )
            assertEquals(listOf(_article.url), repository.removedUrls)
            assertEquals(emptyList<Article>(), viewModel.stateFlow.value.articles)
            cancelAndIgnoreRemainingEvents()
         }
      }
}
