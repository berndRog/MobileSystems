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

// Real ViewModel, Pager, PagingSource and screen; only the HTTP boundary is controlled.
@RunWith(RobolectricTestRunner::class)
// Keep Paging Compose's static UI context inside this Robolectric sandbox.
@Config(
   sdk = [35],
   application = Application::class,
   instrumentedPackages = ["androidx.paging.compose"],
)
@OptIn(ExperimentalCoroutinesApi::class)
class NewsPagingScreenTest {
   private val dispatcher = UnconfinedTestDispatcher()
   private val compose = createComposeRule(ComposeUiTestConfig(effectContext = dispatcher))
   private val context = ApplicationProvider.getApplicationContext<Application>()
   private val viewModels = ViewModelStore()
   private val fixtures = List(40) { index ->
      Article(
         url = if (index == 5 || index == 6) "https://example.test/duplicate" else "https://example.test/$index",
         title = "Article " + index.toString().padStart(3, '0'),
      )
   }
   private val androidFixtures = List(40) { index ->
      Article(
         url = "https://example.test/android/$index",
         title = "Android " + index.toString().padStart(3, '0'),
      )
   }
   // Search text -> articles on the server.
   private val server = ConcurrentHashMap(mapOf("kotlin" to fixtures, "android" to androidFixtures))
   // A gate holds the first page of a search until the test completes it.
   private val gates = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
   // The first page of these searches fails once.
   private val failingSearches = ConcurrentHashMap.newKeySet<String>()
   private val failNextPage = AtomicInteger()
   private val requests = CopyOnWriteArrayList<Int>()
   private val searches = AtomicInteger()
   private var clicked: Article? = null
   private lateinit var items: LazyPagingItems<Article>

   private val cleanup = object : ExternalResource() {
      override fun after() = viewModels.clear()
   }

   @get:Rule val rules: RuleChain = RuleChain
      .outerRule(MainDispatcherRule(dispatcher))
      .around(cleanup)
      .around(compose)

   private fun showScreen(
      failingPage: Int = 0,
      searchFirst: Boolean = true,
   ) {
      failNextPage.set(failingPage)
      val webservice = object : INewsWebservice {
         override suspend fun getEverything(
            searchText: String,
            page: Int,
            pageSize: Int,
            sortBy: String,
            language: String,
         ): NewsResponseDto {
            requests += page
            if (failNextPage.compareAndSet(page, 0)) {
               throw SocketTimeoutException("Controlled append failure")
            }
            if (page == 1) {
               gates[searchText]?.await()
               if (failingSearches.remove(searchText)) {
                  throw SocketTimeoutException("Controlled refresh failure")
               }
            }
            val articles = server.getValue(searchText)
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
            searches.incrementAndGet()
         }
      }
      val viewModel = NewsViewModel(
         readModel = readModel,
         strings = StringProvider(context),
         effectDelegate = EffectDelegate(),
      )
      viewModels.put("news", viewModel)
      if (searchFirst) {
         viewModel.onIntent(NewsIntent.SearchTextChanged("kotlin"))
         viewModel.onIntent(NewsIntent.Search)
      }
      compose.setContent {
         items = viewModel.articles.collectAsLazyPagingItems()
         val state by viewModel.stateFlow.collectAsState()
         AppTheme {
            NewsScreen(
               state = state,
               articles = items,
               errorMessage = { "Load failed" },
               onRetry = items::retry,
               onIntent = { intent ->
                  if (intent is NewsIntent.Detail) clicked = intent.article
                  else viewModel.onIntent(intent)
               },
            )
         }
      }
      if (searchFirst) {
         awaitPaging { items.itemCount == 20 && items.loadState.refresh is LoadState.NotLoading }
      }
   }

   @Test fun appendFailureRetainsLoadedArticles_andRetryRepeatsOnlyTheFailedPage() {
      showScreen(failingPage = 2)
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(19)
      compose.waitForIdle()
      assertTrue("Requests: $requests; states: ${items.loadState}", items.loadState.append is LoadState.Error)
      compose.runOnIdle {
         assertEquals(fixtures.take(20), items.itemSnapshotList.items)
         assertEquals(listOf(1, 2), requests.toList())
      }
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(20)
      compose.onNodeWithText("Load failed").assertIsDisplayed()
      compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()
      awaitAllArticles()
      compose.runOnIdle { assertTrue(items.loadState.append is LoadState.NotLoading) }
      compose.runOnIdle {
         assertEquals(fixtures, items.itemSnapshotList.items)
         assertEquals(listOf(1, 2, 2), requests.toList())
         assertEquals(1, searches.get())
      }
      clickArticle(fixtures[25])
   }

   @Test fun duplicateUrlsAndRepeatedSearch_startAtTheTopWithCurrentClickTargets() {
      showScreen()
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(19)
      awaitAllArticles()
      clickArticle(fixtures[5])
      clickArticle(fixtures[6])
      assertEquals(fixtures[5].url, fixtures[6].url)

      // In the app only a new search refreshes the list.
      // The same search text starts again at the top.
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(5)
      val reversed = fixtures.reversed()
      server["kotlin"] = reversed
      // Like a real request, the first page arrives in a later frame.
      val gate = CompletableDeferred<Unit>()
      gates["kotlin"] = gate
      search("kotlin")
      compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
      gate.complete(Unit)
      awaitPaging {
         items.loadState.refresh is LoadState.NotLoading &&
            items.itemSnapshotList.items.firstOrNull() == reversed.first()
      }
      assertEquals(0f, scrollPosition(), 0.01f)
      compose.runOnIdle {
         assertEquals(reversed.take(items.itemCount), items.itemSnapshotList.items)
         assertEquals(2, searches.get())
      }
      clickArticle(reversed[5])
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(19)
      awaitAllArticles()
      clickArticle(reversed[33])
      clickArticle(reversed[34])
      compose.runOnIdle {
         assertEquals(reversed, items.itemSnapshotList.items)
         assertEquals(listOf(1, 2, 1, 2), requests.toList())
      }
   }

   @Test fun newSearch_hidesOldHitsWhileLoading_andShowsNewHitsFromTheTop() {
      showScreen()
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(15)
      val gate = CompletableDeferred<Unit>()
      gates["android"] = gate

      // When: a new search waits for its first page
      search("android")

      // Then: no old hits, only the loading indicator
      fixtures.forEach { compose.onNodeWithText(it.title).assertDoesNotExist() }
      compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()

      // When: the first page arrives
      gate.complete(Unit)

      // Then: the new hits start in the first row
      awaitPaging {
         items.loadState.refresh is LoadState.NotLoading &&
            items.itemSnapshotList.items.firstOrNull() == androidFixtures.first()
      }
      compose.onNodeWithText(androidFixtures.first().title).assertIsDisplayed()
      assertEquals(0f, scrollPosition(), 0.01f)
   }

   @Test fun failedFirstPageAfterASearch_showsErrorWithoutOldHits_andRetryShowsNewHits() {
      showScreen()
      failingSearches += "android"

      // When: the first page of a new search fails
      search("android")
      awaitPaging { items.loadState.refresh is LoadState.Error }

      // Then: the error replaces the old hits
      compose.onNodeWithText("Load failed").assertIsDisplayed()
      fixtures.forEach { compose.onNodeWithText(it.title).assertDoesNotExist() }

      // When: the user retries
      compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()

      // Then: the new hits appear
      awaitPaging {
         items.loadState.refresh is LoadState.NotLoading &&
            items.itemSnapshotList.items.firstOrNull() == androidFixtures.first()
      }
      compose.onNodeWithText(androidFixtures.first().title).assertIsDisplayed()
      compose.onNodeWithText("Load failed").assertDoesNotExist()
   }

   @Test fun beforeTheFirstSearch_showsNeitherProgressNorNotice() {
      showScreen(searchFirst = false)
      compose.waitForIdle()

      compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
      compose.onNodeWithText(context.getString(R.string.news_empty)).assertDoesNotExist()
      compose.runOnIdle { assertTrue(requests.isEmpty()) }
   }

   @Test fun searchWithoutHits_showsTheEmptyNotice() {
      showScreen()
      server["nothing"] = emptyList()

      search("nothing")
      awaitPaging { items.loadState.refresh is LoadState.NotLoading && items.itemCount == 0 }

      compose.onNodeWithText(context.getString(R.string.news_empty)).assertIsDisplayed()
   }

   private fun search(text: String) {
      compose.onNodeWithTag("newsSearchField").performTextReplacement(text)
      compose.onNodeWithContentDescription(context.getString(R.string.action_search)).performClick()
   }

   private fun awaitPaging(condition: () -> Boolean) {
      // Paging presents snapshot updates on Main; synchronize Compose before inspecting them.
      try {
         compose.waitUntil {
            compose.waitForIdle()
            condition()
         }
      }
      catch (failure: ComposeTimeoutException) {
         val diagnostics = "Requests: $requests; searches: ${searches.get()}; " +
            "count: ${items.itemCount}; states: ${items.loadState}"
         throw AssertionError(diagnostics, failure)
      }
   }

   private fun awaitAllArticles() {
      awaitPaging { items.itemCount == 40 }
   }

   private fun clickArticle(article: Article) {
      val index = server.getValue("kotlin").indexOf(article)
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(index)
      compose.onNodeWithText(article.title).assertIsDisplayed().performClick()
      compose.runOnIdle { assertEquals(article, clicked) }
   }

   private fun scrollPosition(): Float = compose.onNodeWithTag("newsPagingList")
      .fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
}

/*
 * Didaktik und Lernziele
 *
 * Append-Fehler behalten geladene Seiten; Retry wiederholt nur den fehlgeschlagenen
 * Request derselben Paging-Generation. Request-Zähler sichern diese Grenze ab.
 * Positionsbasierte Keys tolerieren doppelte URLs. Nach Refresh darf dieselbe
 * Position einen anderen Artikel anzeigen; Klicks müssen dessen aktuelle Daten liefern.
 * Der Test prüft echten Compose- und Paging-Zustand, keinen vollständigen Process Death.
 */
