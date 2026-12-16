package de.rogallab.mobile.validation.ui.navigation

import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import org.koin.compose.koinInject
import de.rogallab.mobile.shared.ui.navigation.multiple.rememberMultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavDisplay
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigator
import de.rogallab.mobile.shared.ui.navigation.multiple.MultiNavigationState
import de.rogallab.mobile.shared.ui.navigation.PopReason
import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel as entryViewModel
import androidx.navigation3.runtime.entryProvider
import de.rogallab.mobile.shared.ui.effects.rememberSnackbarController
import de.rogallab.mobile.ui.article.comp.ArticleAdapter
import de.rogallab.mobile.ui.articles.ArticlesIntent
import de.rogallab.mobile.ui.articles.comp.ArticlesAdapter
import de.rogallab.mobile.ui.news.comp.NewsAdapter
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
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
import de.rogallab.mobile.domain.repositories.IArticleRepository
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.readmodels.INewsReadModel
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
   private lateinit var harnessState: MultiNavigationState
   private lateinit var harnessNavigator: MultiNavigator
   private val harnessVisits = mutableMapOf<ArticleKey, ArticleViewModel>()
   private val harnessProbes = mutableMapOf<ArticleKey, EntryProbe>()

   private class EntryProbe : ViewModel() {
      var cleared = false
      override fun onCleared() { cleared = true }
   }

   private val dependencies = object : ExternalResource() {
      override fun before() {
         startKoin {
            modules(module {
               single { AppTiming(animationDuration = 160) }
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
                  ArticlesViewModel(get(), get(), EffectDelegate()).also { savedInstances += it }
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

   private fun showApp() {
      compose.setContent {
         CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme { AppNavigation() }
         }
      }
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
      compose.onNodeWithTag("bottomNavigationBar").assertIsDisplayed()
   }

   @Test fun tabsAndArticlesReturnToTheirOrigin_andSaveKeepsTheArticleOpen() {
      showApp()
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
      showApp()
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
      showApp()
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
      showApp()
      selectSaved()
      compose.onNodeWithText(fixtures[0].title).performTouchInput { swipeLeft() }
      val confirmation = context.getString(R.string.confirm_article_delete, fixtures[0].title)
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
      showApp()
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
      showApp()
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

   @Test fun bothOpenArticleStacksRetainTheirVisitsAndModels_withoutRestartingPaging() {
      // Only this technical harness selects tabs while a detail hides the bottom bar.
      compose.setContent {
         CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme { StackHarness() }
         }
      }
      search()
      val list = compose.onNodeWithTag("newsPagingList")
      list.performScrollToIndex(15)
      compose.waitUntil(5_000) { requests.any { it.second == 2 } }
      list.performScrollToIndex(25)
      val row = compose.onNodeWithText(fixtures[25].title).assertIsDisplayed()
      val position = row.getUnclippedBoundsInRoot().top
      val requestsBefore = requests.toList()
      row.performClick()
      awaitArticle()

      lateinit var newsVisit: ArticleKey
      lateinit var newsModel: ArticleViewModel
      lateinit var newsProbe: EntryProbe
      val savedVisit = ArticleKey(article = fixtures[25], allowSave = false)
      compose.runOnIdle {
         newsVisit = harnessState.stackFor(NewsKey).last() as ArticleKey
         newsModel = harnessVisits.getValue(newsVisit)
         newsProbe = harnessProbes.getValue(newsVisit)
         harnessNavigator.selectTab(ArticlesKey)
         assertTrue(harnessNavigator.navigateTo(
            owner = ArticlesKey,
            from = ArticlesKey,
            destination = savedVisit,
         ))
      }
      awaitArticle()
      lateinit var savedModel: ArticleViewModel
      lateinit var savedProbe: EntryProbe
      compose.runOnIdle {
         savedModel = harnessVisits.getValue(savedVisit)
         savedProbe = harnessProbes.getValue(savedVisit)
         assertNotSame(newsModel, savedModel)
         assertNotSame(newsProbe, savedProbe)
         assertNotEquals(newsVisit.entryId, savedVisit.entryId)
      }
      repeat(2) {
         compose.runOnIdle { harnessNavigator.selectTab(NewsKey) }
         awaitArticle()
         compose.runOnIdle {
            assertSame(newsModel, harnessVisits.getValue(newsVisit))
            assertTrue(harnessState.isActive(owner = NewsKey, key = newsVisit))
            assertFalse(harnessState.isActive(owner = ArticlesKey, key = savedVisit))
            assertFalse(newsProbe.cleared)
            assertFalse(savedProbe.cleared)
         }
         assertEquals(1, hostCount())
         compose.runOnIdle { harnessNavigator.selectTab(ArticlesKey) }
         awaitArticle()
         compose.runOnIdle {
            assertSame(savedModel, harnessVisits.getValue(savedVisit))
            assertEquals(listOf(NewsKey, newsVisit), harnessState.stackFor(NewsKey))
            assertEquals(listOf(ArticlesKey, savedVisit), harnessState.stackFor(ArticlesKey))
            assertEquals(requestsBefore, requests.toList())
            assertEquals(1, pagerStarts.get())
            assertEquals(2, visits.size)
         }
         assertEquals(1, hostCount())
      }
      compose.runOnIdle {
         assertTrue(harnessNavigator.navigateBack(
            owner = ArticlesKey,
            from = savedVisit,
            reason = PopReason.SAVE,
         ))
      }
      compose.waitForIdle()
      compose.runOnIdle {
         assertTrue(savedProbe.cleared)
         assertFalse(newsProbe.cleared)
         harnessNavigator.selectTab(NewsKey)
         assertTrue(harnessNavigator.navigateBack(owner = NewsKey, from = newsVisit))
      }
      compose.waitForIdle()
      compose.onNodeWithText(fixtures[25].title).assertIsDisplayed()
      assertEquals(position, compose.onNodeWithText(fixtures[25].title).getUnclippedBoundsInRoot().top)
      compose.runOnIdle {
         assertTrue(newsProbe.cleared)
         assertEquals(requestsBefore, requests.toList())
         assertEquals(1, pagerStarts.get())
         assertEquals(1, newsInstances.size)
         assertEquals(1, savedInstances.size)
      }
      openNews(25)
      compose.runOnIdle {
         val fresh = harnessState.backStack.last() as ArticleKey
         assertNotEquals(newsVisit.entryId, fresh.entryId)
         assertNotSame(newsModel, harnessVisits.getValue(fresh))
         assertFalse(harnessProbes.getValue(fresh).cleared)
         assertEquals(requestsBefore, requests.toList())
         assertEquals(1, pagerStarts.get())
      }
   }

   // Same adapters and hoisted ViewModels as the app, with private access to technical tab selection.
   @Composable
   private fun StackHarness() {
      val timing = koinInject<AppTiming>()

      // Separate state ownership from navigation rules; both live above the destinations.
      val navigationState = rememberMultiNavigationState(topLevelKeys = topLevelKeys)
      val navigator = remember(navigationState) { MultiNavigator(navigationState) }

      // List ViewModels live above the navigation, so they survive tab changes.
      val newsViewModel = koinViewModel<NewsViewModel>()
      val articlesViewModel = koinViewModel<ArticlesViewModel>()

      // Common Snackbar state; the controller survives destination and tab changes.
      val snackbarHostState = remember { SnackbarHostState() }
      val snackbarController = rememberSnackbarController(snackbarHostState)

      SideEffect {
         harnessState = navigationState
         harnessNavigator = navigator
      }

      // Log the initial (or restored) state of every back stack once.
      LaunchedEffect(Unit) { navigator.logStacks("initial") }

      // Bind each provider to its stack owner, including hidden stacks.
      MultiNavDisplay(
         navState = navigationState,
         onSystemBack = navigator::onSystemBack,
         animationDuration = timing.animationDuration,
      ) { owner ->
         entryProvider {
            entry<NewsKey> { key ->
               NewsAdapter(
                  viewModel = newsViewModel,
                  snackbarHostState = snackbarHostState,
                  isActiveDestination = navigationState.isActive(owner = owner, key = key),
                  selectedTopLevel = navigationState.selectedTopLevel,
                  onTopLevelSelected = navigator::selectTab,
                  onError = snackbarController::showError,
                  onNavigateToArticle = { article ->
                     navigator.navigateTo(
                        owner = owner,
                        from = key,
                        destination = ArticleKey(
                           article = article,
                           allowSave = true,
                        ),
                     )
                  },
               )
            }
            entry<ArticlesKey> { key ->
               ArticlesAdapter(
                  viewModel = articlesViewModel,
                  snackbarHostState = snackbarHostState,
                  isActiveDestination = navigationState.isActive(owner = owner, key = key),
                  selectedTopLevel = navigationState.selectedTopLevel,
                  onTopLevelSelected = navigator::selectTab,
                  onMessage = snackbarController::showMessage,
                  onError = snackbarController::showError,
                  onConfirmRemove = { message, actionLabel, url ->
                     snackbarController.showAction(
                        message = message,
                        actionLabel = actionLabel,
                        onAction = { articlesViewModel.onIntent(ArticlesIntent.ConfirmRemove(url)) },
                     )
                  },
                  onNavigateToArticle = { article ->
                     navigator.navigateTo(
                        owner = owner,
                        from = key,
                        destination = ArticleKey(
                           article = article,
                           allowSave = false,
                        ),
                     )
                  },
               )
            }
            entry<ArticleKey> { key ->
               // Detail ViewModel belongs to this entry (ViewModelStore decorator).
               val viewModel = koinViewModel<ArticleViewModel> { parametersOf(key.article) }
               val probe = entryViewModel { EntryProbe() }
               SideEffect {
                  harnessVisits[key] = viewModel
                  harnessProbes[key] = probe
               }
               ArticleAdapter(
                  viewModel = viewModel,
                  allowSave = key.allowSave,
                  snackbarHostState = snackbarHostState,
                  isActiveDestination = navigationState.isActive(owner = owner, key = key),
                  entryId = key.entryId,
                  onBack = { navigator.navigateBack(owner = owner, from = key) },
                  onMessage = snackbarController::showMessage,
                  onError = snackbarController::showError,
               )
            }
         }
      }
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
 * Navigation auf der JVM: AppNavigation, MultiNavDisplay, Adapter und ViewModels.
 * Nur Datenports sind isoliert; Pager/PagingSource und cachedIn bleiben produktiv.
 * Seiten, Scrollposition und Request-Zähler werden über Ziel- und Tabwechsel geprüft.
 * Ein privater Harness verwendet MultiNavigationState, MultiNavigator und MultiNavDisplay für
 * zwei gleichzeitig offene Detail-Stacks. Entry-Probes prüfen die Freigabe ihrer
 * ViewModelStores, ohne eine öffentliche Test-API in AppNavigation einzuführen.
 * Queue, aktive Hosts und Action-Ziele werden durch UI-Aktionen und Effects geprüft.
 * Koin lebt länger als die Compose-Activity. Keine öffentlichen Testparameter,
 * keine Live-API, keine eigenen Wartepausen. IME/Systemleisten, WebView-Rendering
 * und echte Predictive-Back-Gesten bleiben Aufgabe der Android-Layouttests.
 */
