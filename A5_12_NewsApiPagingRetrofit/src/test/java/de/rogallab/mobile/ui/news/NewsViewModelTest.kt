package de.rogallab.mobile.ui.news

import androidx.lifecycle.ViewModelStore
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeNewsReadModel
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsViewModelTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()
   private val strings = FakeStringProvider()
   private val article = Article(url = "https://example.test/a", title = "News")
   private fun vm(readModel: FakeNewsReadModel) =
      NewsViewModel(readModel, strings, EffectDelegate(), AppTiming(0, 0))

   @Test fun blankSearch_emitsValidationWithoutRequest() = runTest {
      val readModel = FakeNewsReadModel()
      val vm = vm(readModel)
      vm.effects.test {
         vm.onIntent(NewsIntent.SearchTextChanged("  "))
         vm.onIntent(NewsIntent.Search)
         assertEquals(NewsEffect.ShowError(strings.getString(R.string.error_search_required)), awaitItem())
         assertTrue(readModel.searchRequests.isEmpty())
         assertFalse(vm.stateFlow.value.hasSearched)
      }
   }

   @Test fun submittedSearch_isTrimmedAndLoadsPagingData() = runTest {
      val readModel = FakeNewsReadModel().apply { searchResult = Result.success(listOf(article)) }
      val vm = vm(readModel)
      val store = ViewModelStore().also { it.put("news", vm) }
      try {
         vm.onIntent(NewsIntent.SearchTextChanged("  kotlin  "))
         assertTrue(readModel.searchRequests.isEmpty())
         vm.onIntent(NewsIntent.Search)
         assertEquals(listOf(article), vm.articles.asSnapshot())
         assertEquals(listOf(FakeNewsReadModel.SearchRequest("kotlin", 1)), readModel.searchRequests)
         assertTrue(vm.stateFlow.value.hasSearched)
      } finally { store.clear() }
   }

   @Test fun typingDoesNotSearch_butRepeatedSubmissionCreatesANewGeneration() = runTest {
      val readModel = FakeNewsReadModel().apply { searchResult = Result.success(listOf(article)) }
      val vm = vm(readModel)
      val store = ViewModelStore().also { it.put("news", vm) }
      try {
         backgroundScope.launch { vm.articles.collectLatest { } }
         vm.onIntent(NewsIntent.SearchTextChanged("kotlin"))
         vm.onIntent(NewsIntent.Search)
         vm.articles.asSnapshot()
         vm.onIntent(NewsIntent.SearchTextChanged("android"))
         advanceUntilIdle()
         assertEquals(1, readModel.searchRequests.size)
         vm.onIntent(NewsIntent.SearchTextChanged("kotlin"))
         vm.onIntent(NewsIntent.Search)
         vm.articles.asSnapshot()
         assertEquals(2, readModel.searchRequests.size)
      } finally { store.clear() }
   }

   @Test fun cachedPages_surviveRecollectionWithoutAnotherRequest() = runTest {
      val readModel = FakeNewsReadModel().apply { searchResult = Result.success(listOf(article)) }
      val vm = vm(readModel)
      val store = ViewModelStore().also { it.put("news", vm) }
      try {
         vm.onIntent(NewsIntent.SearchTextChanged("kotlin"))
         vm.onIntent(NewsIntent.Search)
         assertEquals(listOf(article), vm.articles.asSnapshot())
         assertEquals(listOf(article), vm.articles.asSnapshot())
         assertEquals(1, readModel.searchRequests.size)
      } finally { store.clear() }
   }

   @Test fun aNewSearch_cancelsThePreviousQuery() = runTest {
      var cancelled = false
      val readModel = object : de.rogallab.mobile.domain.readmodels.INewsReadModel by FakeNewsReadModel() {
         override fun searchPaged(searchText: String): kotlinx.coroutines.flow.Flow<androidx.paging.PagingData<Article>> =
            kotlinx.coroutines.flow.flow {
               if (searchText == "old") {
                  try { kotlinx.coroutines.awaitCancellation() }
                  finally { cancelled = true }
               } else FakeNewsReadModel().apply {
                  searchResult = Result.success(listOf(article))
               }.searchPaged(searchText).collect { emit(it) }
            }
      }
      val vm = NewsViewModel(readModel, strings, EffectDelegate(), AppTiming(0, 0))
      val store = ViewModelStore().also { it.put("news", vm) }
      try {
         backgroundScope.launch { vm.articles.collectLatest { } }
         vm.onIntent(NewsIntent.SearchTextChanged("old"))
         vm.onIntent(NewsIntent.Search)
         testScheduler.runCurrent()
         vm.onIntent(NewsIntent.SearchTextChanged("new"))
         vm.onIntent(NewsIntent.Search)
         assertEquals(listOf(article), vm.articles.asSnapshot())
         assertTrue(cancelled)
      } finally { store.clear() }
   }

   @Test fun detail_emitsUnchangedNavigation() = runTest {
      val vm = vm(FakeNewsReadModel())
      vm.effects.test {
         vm.onIntent(NewsIntent.Detail(article))
         assertEquals(NewsEffect.NavigateToArticle(article), awaitItem())
      }
   }
}
