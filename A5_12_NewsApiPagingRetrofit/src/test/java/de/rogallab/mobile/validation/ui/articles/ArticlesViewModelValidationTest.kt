package de.rogallab.mobile.validation.ui.articles

import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeArticleRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.articles.ArticlesEffect
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArticlesViewModelValidationTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _stringProvider = FakeStringProvider()
   private val _article = Article(url = "https://example.test/article", title = "Kotlin News")

   private fun createViewModel(repository: FakeArticleRepository) =
      ArticlesViewModel(
         _repository = repository,
         _strings = _stringProvider,
         effectDelegate = EffectDelegate(),
      )

   @Test
   fun requestRemove_missingArticleEmitsError() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakeArticleRepository(emptyList())
         val viewModel = createViewModel(repository)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(ArticlesIntent.RequestRemove(_article.url))
            val effect = awaitItem() as ArticlesEffect.ShowError
            assertEquals(_stringProvider.getString(R.string.error_article_not_found), effect.message)
            expectNoEvents()
         }
      }

   @Test
   fun confirmRemove_failureKeepsArticleAndEmitsError() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakeArticleRepository(listOf(_article)).apply {
            removeResult = Result.failure(IllegalStateException("remove failed"))
         }
         val viewModel = createViewModel(repository)
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(ArticlesIntent.ConfirmRemove(_article.url))
            advanceUntilIdle()

            val effect = awaitItem() as ArticlesEffect.ShowError
            assertEquals(
               _stringProvider.getString(R.string.error_article_delete),
               effect.message,
            )
            assertEquals(listOf(_article), viewModel.stateFlow.value.articles)
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun requestRemove_withoutTitle_namesSourceOrUrl() =
      runTest(mainDispatcherRule.testDispatcher) {
         val withSource = Article(url = "https://example.test/source", sourceName = "Example News")
         val urlOnly = Article(url = "https://example.test/url")
         val viewModel = createViewModel(FakeArticleRepository(listOf(withSource, urlOnly)))
         advanceUntilIdle()

         viewModel.effects.test {
            viewModel.onIntent(ArticlesIntent.RequestRemove(withSource.url))
            advanceUntilIdle()
            assertEquals(
               _stringProvider.getString(R.string.confirm_article_delete, "Example News"),
               (awaitItem() as ArticlesEffect.ConfirmRemove).message,
            )

            viewModel.onIntent(ArticlesIntent.RequestRemove(urlOnly.url))
            advanceUntilIdle()
            assertEquals(
               _stringProvider.getString(R.string.confirm_article_delete, urlOnly.url),
               (awaitItem() as ArticlesEffect.ConfirmRemove).message,
            )
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun detail_emitsNavigationEffectWithArticle() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = createViewModel(FakeArticleRepository())

         viewModel.effects.test {
            viewModel.onIntent(ArticlesIntent.Detail(_article))
            advanceUntilIdle()

            val effect = awaitItem() as ArticlesEffect.NavigateToArticle
            assertEquals(_article, effect.article)
            cancelAndIgnoreRemainingEvents()
         }
      }
}
