package de.rogallab.mobile.ui.news

import android.app.Application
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
import de.rogallab.mobile.domain.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.news.comp.NewsScreen
import de.rogallab.mobile.ui.theme.AppTheme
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
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

// Echtes ViewModel, Pager, PagingSource und Screen; nur die HTTP-Grenze wird kontrolliert.
@RunWith(RobolectricTestRunner::class)
// Den statischen UI-Context von Paging Compose in dieser Robolectric-Sandbox halten.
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
   private val serverArticles = AtomicReference(fixtures)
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

   private fun showScreen(failingPage: Int = 0) {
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
            val articles = serverArticles.get()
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
         _newsReadModel = readModel,
         _stringProvider = StringProvider(context),
         _effectDelegate = EffectDelegate(),
      )
      viewModels.put("news", viewModel)
      viewModel.onIntent(NewsIntent.SearchTextChanged("kotlin"))
      viewModel.onIntent(NewsIntent.Search)
      compose.setContent {
         items = viewModel.articles.collectAsLazyPagingItems()
         AppTheme {
            NewsScreen(
               state = NewsUiState(searchText = "kotlin", hasSearched = true),
               articles = items,
               errorMessage = { "Append failed" },
               onRetry = items::retry,
               onIntent = { if (it is NewsIntent.Detail) clicked = it.article },
            )
         }
      }
      awaitPaging { items.itemCount == 20 && items.loadState.refresh is LoadState.NotLoading }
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
      compose.onNodeWithText("Append failed").assertIsDisplayed()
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

   @Test fun duplicateUrlsAndReorderedRefreshKeepCurrentContentAndClickTargets() {
      showScreen()
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(19)
      awaitAllArticles()
      clickArticle(fixtures[5])
      clickArticle(fixtures[6])
      assertEquals(fixtures[5].url, fixtures[6].url)

      // Positions-Keys erhalten die Listenposition, nicht die fachliche Identität an dieser Position.
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(5)
      val positionBefore = scrollPosition()
      val reversed = fixtures.reversed()
      compose.runOnIdle {
         serverArticles.set(reversed)
         items.refresh()
      }
      awaitPaging {
         items.loadState.refresh is LoadState.NotLoading &&
            items.itemSnapshotList.items.firstOrNull() == reversed.first()
      }
      assertEquals(positionBefore, scrollPosition(), 0.01f)
      compose.runOnIdle {
         assertEquals(reversed.take(items.itemCount), items.itemSnapshotList.items)
         assertEquals(1, searches.get())
      }
      compose.onNodeWithText(reversed[5].title).assertIsDisplayed().performClick()
      compose.runOnIdle { assertEquals(reversed[5], clicked) }
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(19)
      awaitAllArticles()
      clickArticle(reversed[33])
      clickArticle(reversed[34])
      compose.runOnIdle {
         assertEquals(reversed, items.itemSnapshotList.items)
         assertEquals(listOf(1, 2, 1, 2), requests.toList())
      }
   }

   private fun awaitPaging(condition: () -> Boolean) {
      // Paging stellt Snapshot-Aktualisierungen auf Main bereit; Compose vor deren Prüfung synchronisieren.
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
      val index = serverArticles.get().indexOf(article)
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
