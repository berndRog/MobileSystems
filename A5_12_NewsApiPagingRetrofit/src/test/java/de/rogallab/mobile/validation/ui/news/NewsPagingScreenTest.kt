package de.rogallab.mobile.validation.ui.news

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.R
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.news.NewsIntent
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.news.comp.NewsScreen
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

// Real ViewModel, Pager, PagingSource and screen; only the HTTP boundary is
// controlled.
@RunWith(RobolectricTestRunner::class)
// Keep Paging Compose's static UI context inside this Robolectric sandbox.
@Config(
   sdk = [35],
   application = Application::class,
   instrumentedPackages = ["androidx.paging.compose"],
)
@OptIn(ExperimentalCoroutinesApi::class)
class NewsPagingScreenTest {
   private val _dispatcher = UnconfinedTestDispatcher()
   private val _compose = createComposeRule(ComposeUiTestConfig(effectContext = _dispatcher))
   private val _context = ApplicationProvider.getApplicationContext<Application>()
   private val _viewModels = ViewModelStore()
   private val _fixtures = List(40) { index ->
      Article(
         url = if (index == 5 || index == 6) "https://example.test/duplicate" else "https://example.test/$index",
         title = "Article " + index.toString().padStart(3, '0'),
      )
   }
   private val _androidFixtures = List(40) { index ->
      Article(
         url = "https://example.test/android/$index",
         title = "Android " + index.toString().padStart(3, '0'),
      )
   }
   // Search text -> articles on the server.
   private val _server = ConcurrentHashMap(mapOf("kotlin" to _fixtures, "android" to _androidFixtures))
   // A gate holds the first page of a search until the test completes it.
   private val _gates = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
   // The first page of these searches fails once.
   private val _failingSearches = ConcurrentHashMap.newKeySet<String>()
   private val _failNextPage = AtomicInteger()
   private val _requests = CopyOnWriteArrayList<Int>()
   private val _searches = AtomicInteger()
   private var _clicked: Article? = null
   private lateinit var _items: LazyPagingItems<Article>

   private val _cleanup = object : ExternalResource() {
      override fun after() = _viewModels.clear()
   }

   @get:Rule val rules: RuleChain = RuleChain
      .outerRule(MainDispatcherRule(_dispatcher))
      .around(_cleanup)
      .around(_compose)

   private fun showScreen(
      failingPage: Int = 0,
      searchFirst: Boolean = true,
   ) {
      _failNextPage.set(failingPage)
      val webservice = object : INewsWebservice {
         override suspend fun getEverything(
            searchText: String,
            page: Int,
            pageSize: Int,
            sortBy: String,
            language: String,
         ): NewsResponseDto {
            _requests += page
            if (_failNextPage.compareAndSet(page, 0)) {
               throw SocketTimeoutException("Controlled append failure")
            }
            if (page == 1) {
               _gates[searchText]?.await()
               if (_failingSearches.remove(searchText)) {
                  throw SocketTimeoutException("Controlled refresh failure")
               }
            }
            val articles = _server.getValue(searchText)
            return NewsResponseDto(
               status = "ok",
               totalResults = articles.size,
               articles = articles.drop((page - 1) * pageSize).take(pageSize).map {
                  ArticleRemoteDto(url = it.url, title = it.title)
               },
            )
         }
      }
      val realReadModel = NewsReadModel(
         _newsWebservice = webservice,
         _networkExceptionMapper = NetworkExceptionMapper(),
      )
      val readModel = object : INewsReadModel {
         override fun searchPaged(searchText: String) = realReadModel.searchPaged(searchText).also {
            _searches.incrementAndGet()
         }
      }
      val viewModel = NewsViewModel(
         _readModel = readModel,
         _strings = StringProvider(_context),
         effectDelegate = EffectDelegate(),
      )
      _viewModels.put("news", viewModel)
      if (searchFirst) {
         viewModel.onIntent(NewsIntent.SearchTextChanged("kotlin"))
         viewModel.onIntent(NewsIntent.Search)
      }
      _compose.setContent {
         _items = viewModel.articles.collectAsLazyPagingItems()
         val state by viewModel.stateFlow.collectAsState()
         AppTheme {
            NewsScreen(
               state = state,
               articles = _items,
               errorMessage = { "Load failed" },
               onRetry = _items::retry,
               onIntent = { intent ->
                  if (intent is NewsIntent.Detail) _clicked = intent.article
                  else viewModel.onIntent(intent)
               },
            )
         }
      }
      if (searchFirst) {
         awaitPaging { _items.itemCount == 20 && _items.loadState.refresh is LoadState.NotLoading }
      }
   }

   @Test fun appendFailureRetainsLoadedArticles_andRetryRepeatsOnlyTheFailedPage() {
      showScreen(failingPage = 2)
      _compose.onNodeWithTag("newsPagingList").performScrollToIndex(19)
      _compose.waitForIdle()
      assertTrue("Requests: $_requests; states: ${_items.loadState}", _items.loadState.append is LoadState.Error)
      _compose.runOnIdle {
         assertEquals(_fixtures.take(20), _items.itemSnapshotList.items)
         assertEquals(listOf(1, 2), _requests.toList())
      }
      _compose.onNodeWithTag("newsPagingList").performScrollToIndex(20)
      _compose.onNodeWithText("Load failed").assertIsDisplayed()
      _compose.onNodeWithText(_context.getString(R.string.action_retry)).performClick()
      awaitAllArticles()
      _compose.runOnIdle { assertTrue(_items.loadState.append is LoadState.NotLoading) }
      _compose.runOnIdle {
         assertEquals(_fixtures, _items.itemSnapshotList.items)
         assertEquals(listOf(1, 2, 2), _requests.toList())
         assertEquals(1, _searches.get())
      }
      clickArticle(_fixtures[25])
   }

   @Test fun duplicateUrlsAndRepeatedSearch_startAtTheTopWithCurrentClickTargets() {
      showScreen()
      _compose.onNodeWithTag("newsPagingList").performScrollToIndex(19)
      awaitAllArticles()
      clickArticle(_fixtures[5])
      clickArticle(_fixtures[6])
      assertEquals(_fixtures[5].url, _fixtures[6].url)

      // In the app only a new search refreshes the list.
      // The same search text starts again at the top.
      _compose.onNodeWithTag("newsPagingList").performScrollToIndex(5)
      val reversed = _fixtures.reversed()
      _server["kotlin"] = reversed
      // Like a real request, the first page arrives in a later frame.
      val gate = CompletableDeferred<Unit>()
      _gates["kotlin"] = gate
      search("kotlin")
      _compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
      gate.complete(Unit)
      awaitPaging {
         _items.loadState.refresh is LoadState.NotLoading &&
            _items.itemSnapshotList.items.firstOrNull() == reversed.first()
      }
      assertEquals(0f, scrollPosition(), 0.01f)
      _compose.runOnIdle {
         assertEquals(reversed.take(_items.itemCount), _items.itemSnapshotList.items)
         assertEquals(2, _searches.get())
      }
      clickArticle(reversed[5])
      _compose.onNodeWithTag("newsPagingList").performScrollToIndex(19)
      awaitAllArticles()
      clickArticle(reversed[33])
      clickArticle(reversed[34])
      _compose.runOnIdle {
         assertEquals(reversed, _items.itemSnapshotList.items)
         assertEquals(listOf(1, 2, 1, 2), _requests.toList())
      }
   }

   @Test fun newSearch_hidesOldHitsWhileLoading_andShowsNewHitsFromTheTop() {
      showScreen()
      _compose.onNodeWithTag("newsPagingList").performScrollToIndex(15)
      val gate = CompletableDeferred<Unit>()
      _gates["android"] = gate

      // When: a new search waits for its first page
      search("android")

      // Then: no old hits, only the loading indicator
      _fixtures.forEach { _compose.onNodeWithText(it.title).assertDoesNotExist() }
      _compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()

      // When: the first page arrives
      gate.complete(Unit)

      // Then: the new hits start in the first row
      awaitPaging {
         _items.loadState.refresh is LoadState.NotLoading &&
            _items.itemSnapshotList.items.firstOrNull() == _androidFixtures.first()
      }
      _compose.onNodeWithText(_androidFixtures.first().title).assertIsDisplayed()
      assertEquals(0f, scrollPosition(), 0.01f)
   }

   @Test fun failedFirstPageAfterASearch_showsErrorWithoutOldHits_andRetryShowsNewHits() {
      showScreen()
      _failingSearches += "android"

      // When: the first page of a new search fails
      search("android")
      awaitPaging { _items.loadState.refresh is LoadState.Error }

      // Then: the error replaces the old hits
      _compose.onNodeWithText("Load failed").assertIsDisplayed()
      _fixtures.forEach { _compose.onNodeWithText(it.title).assertDoesNotExist() }

      // When: the user retries
      _compose.onNodeWithText(_context.getString(R.string.action_retry)).performClick()

      // Then: the new hits appear
      awaitPaging {
         _items.loadState.refresh is LoadState.NotLoading &&
            _items.itemSnapshotList.items.firstOrNull() == _androidFixtures.first()
      }
      _compose.onNodeWithText(_androidFixtures.first().title).assertIsDisplayed()
      _compose.onNodeWithText("Load failed").assertDoesNotExist()
   }

   @Test fun beforeTheFirstSearch_showsNeitherProgressNorNotice() {
      showScreen(searchFirst = false)
      _compose.waitForIdle()

      _compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
      _compose.onNodeWithText(_context.getString(R.string.news_empty)).assertDoesNotExist()
      _compose.runOnIdle { assertTrue(_requests.isEmpty()) }
   }

   @Test fun searchWithoutHits_showsTheEmptyNotice() {
      showScreen()
      _server["nothing"] = emptyList()

      search("nothing")
      awaitPaging { _items.loadState.refresh is LoadState.NotLoading && _items.itemCount == 0 }

      _compose.onNodeWithText(_context.getString(R.string.news_empty)).assertIsDisplayed()
   }

   private fun search(text: String) {
      _compose.onNodeWithTag("newsSearchField").performTextReplacement(text)
      _compose.onNodeWithContentDescription(_context.getString(R.string.action_search)).performClick()
   }

   private fun awaitPaging(condition: () -> Boolean) {
      // Paging presents snapshot updates on Main; synchronize Compose before
      // inspecting them.
      try {
         _compose.waitUntil {
            _compose.waitForIdle()
            condition()
         }
      }
      catch (failure: ComposeTimeoutException) {
         val diagnostics = "Requests: $_requests; searches: ${_searches.get()}; " +
            "count: ${_items.itemCount}; states: ${_items.loadState}"
         throw AssertionError(diagnostics, failure)
      }
   }

   private fun awaitAllArticles() {
      awaitPaging { _items.itemCount == 40 }
   }

   private fun clickArticle(article: Article) {
      val index = _server.getValue("kotlin").indexOf(article)
      _compose.onNodeWithTag("newsPagingList").performScrollToIndex(index)
      _compose.onNodeWithText(article.title).assertIsDisplayed().performClick()
      _compose.runOnIdle { assertEquals(article, _clicked) }
   }

   private fun scrollPosition(): Float = _compose.onNodeWithTag("newsPagingList")
      .fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
}
