package de.rogallab.mobile.validation.ui.news

import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeNewsReadModel
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.news.NewsEffect
import de.rogallab.mobile.ui.news.NewsIntent
import de.rogallab.mobile.ui.news.NewsViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsViewModelValidationTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _stringProvider = FakeStringProvider()
   private val _article = Article(url = "https://example.test/article", title = "Kotlin News")

   private fun createViewModel(readModel: INewsReadModel) =
      NewsViewModel(
         _readModel = readModel,
         _strings = _stringProvider,
         effectDelegate = EffectDelegate(),
      )

   @Test
   fun detail_emitsNavigationEffectWithArticle() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = createViewModel(FakeNewsReadModel())

         viewModel.effects.test {
            viewModel.onIntent(NewsIntent.Detail(_article))
            advanceUntilIdle()

            val effect = awaitItem() as NewsEffect.NavigateToArticle
            assertEquals(_article, effect.article)
            cancelAndIgnoreRemainingEvents()
         }
      }

   @Test
   fun blankSearch_keepsTheRunningSearch() =
      runTest(mainDispatcherRule.testDispatcher) {
         // The gate holds the first search until the test releases it.
         val gate = CompletableDeferred<Result<List<Article>>>()
         val readModel = object : INewsReadModel {
            override suspend fun search(
               searchText: String,
               page: Int,
            ): Result<List<Article>> = gate.await()
         }
         val viewModel = createViewModel(readModel)
         viewModel.onIntent(NewsIntent.SearchTextChange("kotlin"))
         viewModel.onIntent(NewsIntent.Search)
         runCurrent()

         viewModel.effects.test {
            viewModel.onIntent(NewsIntent.SearchTextChange(" "))
            viewModel.onIntent(NewsIntent.Search)
            runCurrent()
            val effect = awaitItem() as NewsEffect.ShowError
            assertEquals(_stringProvider.getString(R.string.error_search_required), effect.message)
            assertTrue(viewModel.stateFlow.value.isLoading)

            gate.complete(Result.success(listOf(_article)))
            advanceUntilIdle()
            assertEquals(listOf(_article), viewModel.stateFlow.value.articles)
            assertFalse(viewModel.stateFlow.value.isLoading)
            expectNoEvents()
         }
      }

   @Test
   fun retryWhileLoading_keepsTheFailureAndStartsOnlyOneRequest() =
      runTest(mainDispatcherRule.testDispatcher) {
         val gate = CompletableDeferred<Result<List<Article>>>()
         var requests = 0
         val readModel = object : INewsReadModel {
            override suspend fun search(
               searchText: String,
               page: Int,
            ): Result<List<Article>> {
               requests++
               return if (requests == 1) Result.failure(IllegalStateException("offline")) else gate.await()
            }
         }
         val viewModel = createViewModel(readModel)
         viewModel.onIntent(NewsIntent.SearchTextChange("kotlin"))
         viewModel.onIntent(NewsIntent.Search)
         runCurrent()
         val failure = _stringProvider.getString(R.string.error_news_load)

         viewModel.onIntent(NewsIntent.RetryLoad)
         viewModel.onIntent(NewsIntent.RetryLoad)
         runCurrent()
         assertEquals(2, requests)
         assertEquals(failure, viewModel.stateFlow.value.loadFailure)
         assertTrue(viewModel.stateFlow.value.isLoading)

         gate.complete(Result.success(listOf(_article)))
         advanceUntilIdle()
         assertEquals(listOf(_article), viewModel.stateFlow.value.articles)
         assertFalse(viewModel.stateFlow.value.isLoading)
         assertNull(viewModel.stateFlow.value.loadFailure)
      }

   @Test
   fun retryWithoutLoadFailure_startsNoSearch() =
      runTest(mainDispatcherRule.testDispatcher) {
         val readModel = FakeNewsReadModel()
         val viewModel = createViewModel(readModel)
         viewModel.onIntent(NewsIntent.SearchTextChange("kotlin"))

         viewModel.onIntent(NewsIntent.RetryLoad)
         advanceUntilIdle()

         assertTrue(readModel.searchRequests.isEmpty())
         assertFalse(viewModel.stateFlow.value.hasSearched)
      }
}
