package de.rogallab.mobile.validation.ui.article

import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeArticleRepository
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.article.ArticleEffect
import de.rogallab.mobile.ui.article.ArticleIntent
import de.rogallab.mobile.ui.article.ArticleViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArticleViewModelValidationTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _stringProvider = FakeStringProvider()
   private val _article = Article(
      url = "https://example.test/article",
      title = "Kotlin News",
   )

   private fun createViewModel(repository: FakeArticleRepository) =
      ArticleViewModel(
         article = _article,
         _repository = repository,
         strings = _stringProvider,
         effectDelegate = EffectDelegate(),
      )

   @Test
   fun save_failureEmitsErrorWithoutStoredArticle() =
      runTest(mainDispatcherRule.testDispatcher) {
         val repository = FakeArticleRepository().apply {
            saveResult = Result.failure(IllegalStateException("save failed"))
         }
         val viewModel = createViewModel(repository)

         viewModel.effects.test {
            viewModel.onIntent(ArticleIntent.Save)
            advanceUntilIdle()

            val effect = awaitItem() as ArticleEffect.ShowError
            assertEquals(
               _stringProvider.getString(R.string.error_article_save),
               effect.message,
            )
            assertEquals(emptyList<Article>(), repository.saved)
            cancelAndIgnoreRemainingEvents()
         }
      }
}
