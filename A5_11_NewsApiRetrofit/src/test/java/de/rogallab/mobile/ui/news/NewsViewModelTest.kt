package de.rogallab.mobile.ui.news

import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeNewsReadModel
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsViewModelTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val stringProvider = FakeStringProvider()
   private val article = Article(
      url = "https://example.test/article",
      title = "Kotlin News",
   )

   private fun createViewModel(readModel: INewsReadModel) =
      NewsViewModel(
         readModel = readModel,
         strings = stringProvider,
         effectDelegate = EffectDelegate(),
      )

   private fun NewsViewModel.searchFor(text: String) {
      onIntent(NewsIntent.SearchTextChanged(text))
      onIntent(NewsIntent.Search)
   }

   @Test
   fun search_blankText_emitsRequiredErrorWithoutReadModelCall() =
      runTest(mainDispatcherRule.testDispatcher) {
         val readModel = FakeNewsReadModel()
         val viewModel = createViewModel(readModel)

         viewModel.effects.test {
            viewModel.searchFor("   ")
            advanceUntilIdle()

            val effect = awaitItem() as NewsEffect.ShowError
            assertEquals(
               stringProvider.getString(R.string.error_search_required),
               effect.message,
            )
            assertTrue(readModel.searchRequests.isEmpty())
            assertFalse(viewModel.stateFlow.value.hasSearched)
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

         viewModel.searchFor("  kotlin  ")
         advanceUntilIdle()

         assertEquals(
            FakeNewsReadModel.SearchRequest("kotlin", 1),
            readModel.searchRequests.single(),
         )
         val state = viewModel.stateFlow.value
         assertEquals(listOf(article), state.articles)
         assertFalse(state.isLoading)
         assertTrue(state.hasSearched)
      }

   @Test
   fun search_withoutHits_isAnEmptyResultWithoutFailure() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = createViewModel(FakeNewsReadModel())

         viewModel.searchFor("unknown")
         advanceUntilIdle()

         val state = viewModel.stateFlow.value
         assertTrue(state.hasSearched)
         assertTrue(state.articles.isEmpty())
         assertNull(state.loadFailure)
         assertFalse(state.isLoading)
      }

   @Test
   fun secondSearch_replacesTheRunningFirstSearch() =
      runTest(mainDispatcherRule.testDispatcher) {
         // Each gate holds one search until the test releases it.
         val first = Article(url = "https://example.test/first", title = "First")
         val second = Article(url = "https://example.test/second", title = "Second")
         val gates = mapOf(
            "first" to CompletableDeferred<Result<List<Article>>>(),
            "second" to CompletableDeferred<Result<List<Article>>>(),
         )
         val readModel = object : INewsReadModel {
            override suspend fun search(
               searchText: String,
               page: Int,
            ): Result<List<Article>> = gates.getValue(searchText).await()
         }
         val viewModel = createViewModel(readModel)

         viewModel.searchFor("first")
         runCurrent()
         viewModel.searchFor("second")
         runCurrent()

         // The cancelled first search changes neither hits nor loading.
         gates.getValue("first").complete(Result.success(listOf(first)))
         advanceUntilIdle()
         assertTrue(viewModel.stateFlow.value.isLoading)
         assertTrue(viewModel.stateFlow.value.articles.isEmpty())

         gates.getValue("second").complete(Result.success(listOf(second)))
         advanceUntilIdle()
         assertEquals(listOf(second), viewModel.stateFlow.value.articles)
         assertFalse(viewModel.stateFlow.value.isLoading)
      }

   @Test
   fun loadFailure_thenRetry_showsTheArticles() =
      runTest(mainDispatcherRule.testDispatcher) {
         val readModel = FakeNewsReadModel().apply {
            searchResult = Result.failure(IllegalStateException("network failed"))
         }
         val viewModel = createViewModel(readModel)

         viewModel.searchFor("kotlin")
         advanceUntilIdle()
         assertEquals(
            stringProvider.getString(R.string.error_news_load),
            viewModel.stateFlow.value.loadFailure,
         )
         assertFalse(viewModel.stateFlow.value.isLoading)

         readModel.searchResult = Result.success(listOf(article))
         viewModel.onIntent(NewsIntent.RetryLoad)
         advanceUntilIdle()

         val state = viewModel.stateFlow.value
         assertNull(state.loadFailure)
         assertEquals(listOf(article), state.articles)
         assertEquals(listOf("kotlin", "kotlin"), readModel.searchRequests.map { it.searchText })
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
 * - ReadModel-Aufrufe, Ladezustand und Retry gemeinsam absichern.
 */
