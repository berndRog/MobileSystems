package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import androidx.paging.PagingData
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.domain.IArticleRepository
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.INewsReadModel
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeArticleRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.news.NewsEffect
import de.rogallab.mobile.ui.news.NewsViewModel
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

/**
 * Production Compose navigation on Robolectric. Only the data ports are isolated:
 * real ViewModels, Pager/PagingSource, adapters, Scaffolds and WebView construction.
 * Native WebView rendering, IME/insets and system gestures remain device tests.
 */
@RunWith(RobolectricTestRunner::class)
// Keep Paging Compose's static UI context inside this Robolectric sandbox.
@Config(
   sdk = [35],
   application = Application::class,
   instrumentedPackages = ["androidx.paging.compose"],
)
@OptIn(ExperimentalCoroutinesApi::class)
class AppNavigationTest {
   // Share one scheduler between ViewModel Main and Compose effects; animations use virtual time.
   private val dispatcher = UnconfinedTestDispatcher()
   private val mainDispatcherRule = MainDispatcherRule(dispatcher)
   private val compose = createComposeRule(ComposeUiTestConfig(effectContext = dispatcher))
   private val context = ApplicationProvider.getApplicationContext<Application>()
   private val fixtures = List(60) { index ->
      Article(url = "data:text/html,<html><body>Fixture $index</body></html>", title = "Fixture article $index")
   }
   private val repository = FakeArticleRepository(fixtures.take(2))
   private val newsEffects = EffectDelegate<NewsEffect>()
   private val newsInstances = mutableListOf<NewsViewModel>()
   private val savedInstances = mutableListOf<ArticlesViewModel>()
   private val visits = mutableListOf<ArticleViewModel>()
   private val pagerStarts = AtomicInteger()
   private val requests = CopyOnWriteArrayList<Pair<String, Int>>()

   private val dependencies = object : ExternalResource() {
      override fun before() {
         startKoin {
            modules(module {
               single { AppTiming(delayRead = 0, delayWrite = 0, animationDuration = 160) }
               single<IStringProvider> { StringProvider(context) }
               single<IArticleRepository> { repository }
               single<INewsReadModel> {
                  val web = object : INewsWebservice {
                     override suspend fun getEverything(
                        searchText: String, page: Int, pageSize: Int, sortBy: String, language: String,
                     ): NewsResponseDto {
                        requests += searchText to page
                        return NewsResponseDto(
                           status = "ok", totalResults = fixtures.size,
                           articles = fixtures.drop((page - 1) * pageSize).take(pageSize).map {
                              ArticleRemoteDto(url = it.url, title = it.title)
                           },
                        )
                     }
                  }
                  val real = NewsReadModel(web, NetworkExceptionMapper())
                  object : INewsReadModel {
                     override fun searchPaged(searchText: String): Flow<PagingData<Article>> {
                        pagerStarts.incrementAndGet()
                        return real.searchPaged(searchText)
                     }
                  }
               }
               viewModel { NewsViewModel(get(), get(), newsEffects).also { newsInstances += it } }
               viewModel {
                  ArticlesViewModel(get(), get(), EffectDelegate(), get()).also { savedInstances += it }
               }
               viewModel { parameters ->
                  ArticleViewModel(parameters.get(), get(), get(), EffectDelegate()).also { visits += it }
               }
            })
         }
      }

      override fun after() = stopKoin()
   }

   // Dispose the Compose activity and its entry ViewModels before closing Koin.
   @get:Rule val rules: RuleChain = RuleChain.outerRule(mainDispatcherRule).around(dependencies).around(compose)

   @Before fun showApp() {
      compose.setContent {
         CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme { AppNavigation() }
         }
      }
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
      compose.onNodeWithTag("bottomNavigationBar").assertIsDisplayed()
   }

   @Test fun tabsAndArticlesReturnToTheirOrigin_andSaveKeepsTheArticleOpen() {
      search()
      openNews(0)
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      compose.onNodeWithTag("articleSaveFab").performClick()
      val message = text(R.string.message_article_saved)
      awaitMessage(message)
      compose.onNodeWithTag("articleSaveFab").assertIsDisplayed()
      compose.runOnIdle { assertEquals(listOf(fixtures[0]), repository.saved) }
      dismiss(message)
      back()
      selectSaved()
      compose.onNodeWithText(text(R.string.nav_saved)).assertIsSelected()
      compose.onNodeWithTag("bottomNavigationBar").assertIsDisplayed()
      openSaved()
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      compose.onNodeWithTag("articleSaveFab").assertDoesNotExist()
      back()
      compose.onNodeWithText(text(R.string.articles_title)).assertIsDisplayed()
      selectNews()
      compose.onNodeWithTag("newsSearchField").assertTextContains("Kotlin")
      compose.onNodeWithText(fixtures[0].title).assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(1, newsInstances.size)
         assertEquals(1, savedInstances.size)
         assertEquals(2, visits.size)
      }
      assertEquals(1, hostCount())
   }

   @Test fun loadedPagesAndScrollPositionSurviveArticleAndTabChanges_withoutNewRequests() {
      search()
      val list = compose.onNodeWithTag("newsPagingList")
      list.performScrollToIndex(15)
      compose.waitForIdle()
      compose.waitUntil(5_000) { requests.any { it.second == 2 } }
      list.performScrollToIndex(25)
      compose.waitForIdle()
      val row = compose.onNodeWithText(fixtures[25].title).assertIsDisplayed()
      val before = row.getUnclippedBoundsInRoot().top
      val requestsBefore = requests.toList()
      row.performClick()
      awaitArticle()
      back()
      compose.onNodeWithText(fixtures[25].title).assertIsDisplayed()
      assertEquals(before, compose.onNodeWithText(fixtures[25].title).getUnclippedBoundsInRoot().top)
      selectSaved()
      selectNews()
      compose.onNodeWithText(fixtures[25].title).assertIsDisplayed()
      assertEquals(before, compose.onNodeWithText(fixtures[25].title).getUnclippedBoundsInRoot().top)
      compose.runOnIdle {
         assertEquals(requestsBefore, requests.toList())
         assertEquals(1, pagerStarts.get())
         assertEquals(1, newsInstances.size)
      }
   }

   @Test fun queueSurvivesNavigation_withOneHostDuringTransitions() {
      search()
      emitNews(NewsEffect.ShowError("First queued"))
      awaitMessage("First queued")
      emitNews(NewsEffect.ShowError("Second queued"))
      emitNews(NewsEffect.ShowError("Third queued"))
      compose.waitForIdle()
      compose.mainClock.autoAdvance = false
      compose.onNodeWithText(fixtures[0].title).performClick()
      checkTransition()
      back()
      checkTransition()
      selectSaved()
      checkTransition()
      selectNews()
      checkTransition()
      compose.mainClock.autoAdvance = true
      for (message in listOf("First queued", "Second queued", "Third queued")) {
         awaitMessage(message)
         dismiss(message)
      }
   }

   @Test fun deleteActionAfterTabAndArticleChanges_targetsOriginalUrlExactlyOnce() {
      selectSaved()
      compose.onNodeWithText(fixtures[0].title).performTouchInput { swipeLeft() }
      val confirmation = text(R.string.confirm_article_delete)
      awaitMessage(confirmation)
      openSaved()
      awaitMessage(confirmation)
      back()
      selectNews()
      search()
      openNews(1)
      awaitMessage(confirmation)
      compose.runOnIdle { assertTrue(repository.removedUrls.isEmpty()) }
      compose.onNodeWithText(text(R.string.action_confirm)).performClick()
      compose.waitForIdle()
      compose.runOnIdle { assertEquals(listOf(fixtures[0].url), repository.removedUrls) }
      back()
      selectSaved()
      compose.onNodeWithText(fixtures[0].title).assertDoesNotExist()
      compose.onNodeWithText(fixtures[1].title).assertIsDisplayed()
      compose.runOnIdle {
         assertEquals(listOf(fixtures[0].url), repository.removedUrls)
         assertEquals(1, savedInstances.size)
      }
   }

   @Test fun lateNewsEffectDuringTabChange_cannotOpenAnArticleInEitherStack() {
      search()
      compose.mainClock.autoAdvance = false
      selectSaved()
      compose.mainClock.advanceTimeByFrame()
      emitNews(NewsEffect.NavigateToArticle(fixtures[1]))
      checkTransition()
      compose.mainClock.autoAdvance = true
      compose.onNodeWithText(text(R.string.articles_title)).assertIsDisplayed()
      compose.onNodeWithTag("articleSaveFab").assertDoesNotExist()
      selectNews()
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
      compose.onNodeWithText(fixtures[0].title).assertIsDisplayed()
      compose.runOnIdle { assertTrue(visits.isEmpty()) }
   }

   @Test fun repeatedVisitsHaveIndependentEntries_inBothTabs() {
      search()
      openNews(0)
      val firstHost = articleHostTag()
      back()
      openNews(0)
      val secondHost = articleHostTag()
      assertNotEquals(firstHost, secondHost)
      back()
      selectSaved()
      openSaved()
      val savedHost = articleHostTag()
      assertNotEquals(firstHost, savedHost)
      assertNotEquals(secondHost, savedHost)
      compose.onNodeWithTag("articleSaveFab").assertDoesNotExist()
      back()
      compose.onNodeWithText(text(R.string.articles_title)).assertIsDisplayed()
      selectNews()
      compose.onNodeWithTag("newsSearchField").assertTextContains("Kotlin")
      compose.runOnIdle { assertEquals(3, visits.size) }
   }

   private fun text(id: Int) = context.getString(id)

   private fun search() {
      compose.onNodeWithTag("newsSearchField").performTextInput("Kotlin")
      compose.waitForIdle()
      compose.runOnIdle { assertEquals("Kotlin", newsInstances.single().stateFlow.value.searchText) }
      compose.onNodeWithContentDescription(text(R.string.action_search)).performClick()
      compose.waitForIdle()
      compose.runOnIdle { assertTrue("Search must be submitted", newsInstances.single().stateFlow.value.hasSearched) }
      compose.waitUntil(5_000) {
         compose.onAllNodesWithText(fixtures[0].title).fetchSemanticsNodes().isNotEmpty()
      }
      compose.waitForIdle()
   }

   private fun openNews(index: Int) {
      compose.onNodeWithTag("newsPagingList").performScrollToIndex(index)
      compose.onNodeWithText(fixtures[index].title).performClick()
      awaitArticle()
   }

   private fun openSaved() {
      compose.onNodeWithText(fixtures[0].title).performScrollTo().performClick()
      awaitArticle()
   }

   private fun awaitArticle() {
      compose.waitForIdle()
      compose.onNodeWithText(text(R.string.article_title)).assertIsDisplayed()
   }

   private fun back() {
      compose.onNodeWithContentDescription(text(R.string.action_back)).performClick()
      compose.waitForIdle()
   }

   private fun selectSaved() = select(R.string.nav_saved)
   private fun selectNews() = select(R.string.nav_news)
   private fun select(label: Int) {
      compose.onNode(hasText(text(label)) and hasClickAction()).performClick()
      compose.waitForIdle()
   }

   private fun emitNews(effect: NewsEffect) = runBlocking { newsEffects.emit(effect) }

   private fun awaitMessage(message: String) {
      compose.waitForIdle()
      compose.waitUntil(5_000) { compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty() }
      compose.onNodeWithText(message).assertIsDisplayed()
      assertEquals(1, hostCount())
   }

   private fun dismiss(message: String) {
      compose.onNode(
         SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss) and hasAnyDescendant(hasText(message)),
         useUnmergedTree = true,
      ).performSemanticsAction(SemanticsActions.Dismiss) { it() }
      compose.waitForIdle()
   }

   private fun hostCount() = compose.onAllNodes(
      SemanticsMatcher("Snackbar host") { node ->
         val tag = node.config.getOrNull(SemanticsProperties.TestTag)
         tag == "newsSnackbarHost" || tag == "articlesSnackbarHost" ||
            tag?.startsWith("articleSnackbarHost:") == true
      }, useUnmergedTree = true,
   ).fetchSemanticsNodes().size

   private fun articleHostTag(): String {
      assertEquals(1, hostCount())
      return compose.onAllNodes(
         SemanticsMatcher("Article Snackbar host") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("articleSnackbarHost:") == true
         }, useUnmergedTree = true,
      ).fetchSemanticsNodes().single().config[SemanticsProperties.TestTag]
   }

   private fun checkTransition() {
      repeat(12) {
         compose.mainClock.advanceTimeBy(100)
         assertTrue("At most one host during a transition", hostCount() <= 1)
      }
      assertEquals(1, hostCount())
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigationTest ergänzt State- und BottomNavigation-Tests um echte Compose-
 * Navigation auf der JVM: AppNavigation, AppNavDisplay, Adapter und ViewModels.
 * Nur Datenports sind isoliert; Pager/PagingSource und cachedIn bleiben produktiv.
 * Seiten, Scrollposition und Request-Zähler werden über Ziel- und Tabwechsel geprüft.
 * Queue, aktive Hosts und Action-Ziele werden durch UI-Aktionen und Effects geprüft.
 * Koin lebt länger als die Compose-Activity. Keine öffentlichen Testparameter,
 * keine Live-API, keine eigenen Wartepausen. IME/Systemleisten, WebView-Rendering
 * und echte Predictive-Back-Gesten bleiben Aufgabe der Android-Layouttests.
 */
