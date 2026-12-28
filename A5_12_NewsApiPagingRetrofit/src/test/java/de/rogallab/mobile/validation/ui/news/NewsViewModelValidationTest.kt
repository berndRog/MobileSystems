package de.rogallab.mobile.validation.ui.news

import androidx.lifecycle.ViewModelStore
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeNewsReadModel
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.news.NewsEffect
import de.rogallab.mobile.ui.news.NewsIntent
import de.rogallab.mobile.ui.news.NewsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsViewModelValidationTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()
   private val _strings = FakeStringProvider()
   private val _article = Article(url = "https://example.test/a", title = "News")
   private fun vm(readModel: FakeNewsReadModel) =
      NewsViewModel(readModel, _strings, EffectDelegate())

   @Test fun typingDoesNotSearch_butRepeatedSubmissionCreatesANewGeneration() = runTest {
      val readModel = FakeNewsReadModel().apply { searchResult = Result.success(listOf(_article)) }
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
      val readModel = FakeNewsReadModel().apply { searchResult = Result.success(listOf(_article)) }
      val vm = vm(readModel)
      val store = ViewModelStore().also { it.put("news", vm) }
      try {
         vm.onIntent(NewsIntent.SearchTextChanged("kotlin"))
         vm.onIntent(NewsIntent.Search)
         assertEquals(listOf(_article), vm.articles.asSnapshot())
         assertEquals(listOf(_article), vm.articles.asSnapshot())
         assertEquals(1, readModel.searchRequests.size)
      } finally { store.clear() }
   }

   @Test fun detail_emitsUnchangedNavigation() = runTest {
      val vm = vm(FakeNewsReadModel())
      vm.effects.test {
         vm.onIntent(NewsIntent.Detail(_article))
         assertEquals(NewsEffect.NavigateToArticle(_article), awaitItem())
      }
   }
}
