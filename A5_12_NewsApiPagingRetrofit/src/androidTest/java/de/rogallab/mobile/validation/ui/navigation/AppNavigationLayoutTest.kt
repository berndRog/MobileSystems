package de.rogallab.mobile.validation.ui.navigation

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.paging.PagingData
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.remote.dtos.ArticleRemoteDto
import de.rogallab.mobile.data.remote.dtos.NewsResponseDto
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import kotlinx.coroutines.flow.Flow
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.rogallab.mobile.R
import de.rogallab.mobile.di.articleEffectQualifier
import de.rogallab.mobile.di.articlesEffectQualifier
import de.rogallab.mobile.di.newsEffectQualifier
import de.rogallab.mobile.domain.repositories.IArticleRepository
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.article.ArticleEffect
import de.rogallab.mobile.ui.articles.ArticlesEffect
import de.rogallab.mobile.ui.navigation.comp.AppNavigation
import de.rogallab.mobile.ui.news.NewsEffect
import de.rogallab.mobile.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module

// Real navigation and adapters; isolated data ports and inline HTML need no API
// or web server.
@RunWith(AndroidJUnit4::class)
class AppNavigationLayoutTest {
   @get:Rule val compose = createComposeRule()
   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private lateinit var rootView: View
   private val first = Article(url = "data:text/html,<html><body>First fixture</body></html>", title = "First article")
   private val second = Article(url = "data:text/html,<html><body>Second fixture</body></html>", title = "Second article")
   private val saved = MutableStateFlow(Result.success(listOf(first)))
   private val removed = mutableListOf<String>()
   private val stored = mutableListOf<Article>()
   private var saveFailure: Throwable? = null
   private val newsEffects = EffectDelegate<NewsEffect>()
   private val savedEffects = EffectDelegate<ArticlesEffect>()
   private val articleEffects = mutableListOf<EffectDelegate<ArticleEffect>>()
   private val pagerStarts = AtomicInteger()
   private val failNextPage = AtomicInteger(0)
   private val pageRequests = java.util.Collections.synchronizedList(mutableListOf<Pair<String, Int>>())
   private val fixtures get() = List(100) { index ->
      when (index) {
         0 -> first
         1 -> second
         else -> Article(
            url = "data:text/html,<html><body>Fixture $index</body></html>",
            title = "Paging article $index",
         )
      }
   }
   private val overrides = module {
      single<INewsReadModel> {
         val web = object : INewsWebservice {
            override suspend fun getEverything(
               searchText: String, page: Int, pageSize: Int, sortBy: String, language: String,
            ): NewsResponseDto {
               pageRequests += searchText to page
               if (failNextPage.compareAndSet(page, 0)) throw SocketTimeoutException("Controlled page failure")
               return NewsResponseDto(
                  status = "ok",
                  totalResults = fixtures.size,
                  articles = fixtures.drop((page - 1) * pageSize).take(pageSize).map {
                     ArticleRemoteDto(url = it.url, title = it.title)
                  },
               )
            }
         }
         val delegate = NewsReadModel(web, NetworkExceptionMapper())
         object : INewsReadModel {
            override fun searchPaged(searchText: String): Flow<PagingData<Article>> {
               pagerStarts.incrementAndGet()
               return delegate.searchPaged(searchText)
            }
         }
      }
      single<IArticleRepository> {
         object : IArticleRepository {
            override fun observeAll() = saved
            override suspend fun save(article: Article): Result<Unit> {
               saveFailure?.let { return Result.failure(it) }
               stored += article
               saved.value = Result.success((saved.value.getOrThrow().filterNot { it.url == article.url }) + article)
               return Result.success(Unit)
            }
            override suspend fun remove(url: String): Result<Unit> {
               removed += url
               saved.value = Result.success(saved.value.getOrThrow().filterNot { it.url == url })
               return Result.success(Unit)
            }
         }
      }
      factory<EffectDelegate<NewsEffect>>(newsEffectQualifier) { newsEffects }
      factory<EffectDelegate<ArticlesEffect>>(articlesEffectQualifier) { savedEffects }
      factory<EffectDelegate<ArticleEffect>>(articleEffectQualifier) {
         EffectDelegate<ArticleEffect>().also { articleEffects += it }
      }
   }

   @Before fun setUp() {
      loadKoinModules(overrides)
      compose.setContent {
         rootView = LocalView.current
         CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme { AppNavigation() }
         }
      }
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
   }

   @After fun tearDown() { unloadKoinModules(overrides) }

   @Test fun tabsRetainSearchResultsAndEntryViewModels_andArticlesReturnToTheirOrigin() {
      assertStatusInset(R.string.news_title)
      search()
      openFirst()
      assertStatusInset(R.string.article_title)
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      compose.onNodeWithTag("articleSaveFab").performClick()
      awaitMessage(context.getString(R.string.message_article_saved))
      dismissMessage(context.getString(R.string.message_article_saved))
      compose.runOnIdle { assertEquals(listOf(first), stored) }
      toolbarBack()
      compose.onNodeWithTag("bottomNavigationBar").assertIsDisplayed()
      selectSaved()
      awaitText("First article")
      assertStatusInset(R.string.articles_title)
      compose.onNodeWithTag("bottomNavigationBar").assertIsDisplayed()
      openFirst()
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      compose.onNodeWithTag("articleSaveFab").assertDoesNotExist()
      Espresso.pressBack()
      compose.onNodeWithText(context.getString(R.string.articles_title)).assertIsDisplayed()
      selectNews()
      compose.onNodeWithText("Kotlin", useUnmergedTree = true).assertIsDisplayed()
      compose.onNodeWithText("First article").assertIsDisplayed()
      compose.runOnIdle { assertEquals(2, articleEffects.size) }
      assertEquals(1, hostCount())
   }

   @Test fun snackbarUsesTheSameScaffoldAsArticleFab_andListBottomNavigation() {
      emitNews(NewsEffect.ShowError("List message"))
      awaitMessage("List message")
      assertAbove(message = "List message", tag = "bottomNavigationBar")
      dismissMessage("List message")
      search()
      openFirst()
      emitArticle(ArticleEffect.ShowError("Article message"))
      awaitMessage("Article message")
      assertAbove(message = "Article message", tag = "articleSaveFab")
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      dismissMessage("Article message")
      toolbarBack()
      selectSaved()
      emitSaved(ArticlesEffect.ShowError("Saved list message"))
      awaitMessage("Saved list message")
      assertAbove(message = "Saved list message", tag = "bottomNavigationBar")
   }

   @Test fun searchScaffoldKeepsSnackbarAndBottomNavigationAboveIme_withSingleStatusInset() {
      // Only typing: a search would close the keyboard.
      compose.onNodeWithTag("newsSearchField").performTextInput("Kotlin")
      awaitImeVisible()
      emitNews(NewsEffect.ShowError("Keyboard message"))
      awaitMessage("Keyboard message")
      val insets = ViewCompat.getRootWindowInsets(rootView)!!
      val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
      assertTrue("The IME must be visible", ime > 0)
      val bar = compose.onNodeWithTag("bottomNavigationBar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
      assertTrue("Bottom navigation stays above IME", bar.bottom <= rootView.height - ime + 2f)
      assertAbove(message = "Keyboard message", tag = "bottomNavigationBar")
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
      val status = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
      val titleTop = compose.onNodeWithText(context.getString(R.string.news_title)).fetchSemanticsNode().boundsInRoot.top
      assertTrue(titleTop >= status)
      assertTrue(titleTop < status + 64 * context.resources.displayMetrics.density)
      dismissMessage("Keyboard message")
      Espresso.closeSoftKeyboard()
   }

   @Test fun searchIcon_closesKeyboard_andShowsFirstHit() {
      assertSearchClosesKeyboard {
         compose.onNodeWithContentDescription(context.getString(R.string.action_search)).performClick()
      }
   }

   @Test fun imeSearchAction_closesKeyboard_andShowsFirstHit() {
      assertSearchClosesKeyboard {
         compose.onNodeWithTag("newsSearchField").performImeAction()
      }
   }

   private fun assertSearchClosesKeyboard(startSearch: () -> Unit) {
      // Given: text typed, keyboard open
      compose.onNodeWithTag("newsSearchField").performTextInput("Kotlin")
      awaitImeVisible()
      // When
      startSearch()
      // Then: keyboard closed, first hit visible
      compose.waitUntil(5_000) { imeBottom() == 0 }
      awaitText("First article")
      compose.onNodeWithText("First article").assertIsDisplayed()
   }

   private fun imeBottom(): Int = ViewCompat.getRootWindowInsets(rootView)
      ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0

   private fun awaitImeVisible() {
      compose.waitUntil(5_000) { imeBottom() > 0 }
   }

   @Test fun navigationEffectFromOutgoingNewsCannotPushIntoTheSelectedSavedStack() {
      search()
      compose.mainClock.autoAdvance = false
      compose.onNode(hasText(context.getString(R.string.nav_saved)) and hasClickAction()).performClick()
      compose.mainClock.advanceTimeBy(16)
      // The outgoing list is still composed, but no longer owns navigation.
      emitNews(NewsEffect.NavigateToArticle(second))
      checkTransition()
      compose.mainClock.autoAdvance = true
      compose.onNodeWithText(context.getString(R.string.articles_title)).assertIsDisplayed()
      compose.onNodeWithTag("articleSaveFab").assertDoesNotExist()
      selectNews()
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
      compose.onNodeWithText("First article").assertIsDisplayed()
   }

   @Test fun queuedMessagesSurviveRapidPushPopAndTabTransitions_withOneHost() {
      search()
      emitNews(NewsEffect.ShowError("First queued"))
      awaitMessage("First queued")
      emitNews(NewsEffect.ShowError("Second queued"))
      emitNews(NewsEffect.ShowError("Third queued"))
      compose.mainClock.autoAdvance = false
      repeat(2) {
         compose.onNodeWithText("First article").performClick()
         checkTransition("First queued")
         compose.onNodeWithContentDescription(context.getString(R.string.action_back)).performClick()
         checkTransition("First queued")
         compose.onNode(hasText(context.getString(R.string.nav_saved)) and hasClickAction()).performClick()
         checkTransition("First queued")
         compose.onNode(hasText(context.getString(R.string.nav_news)) and hasClickAction()).performClick()
         checkTransition("First queued")
      }
      compose.mainClock.autoAdvance = true
      for (message in listOf("First queued", "Second queued", "Third queued")) {
         awaitMessage(message)
         dismissMessage(message)
      }
   }

   @Test fun deleteActionAfterArticleAndTabChanges_targetsOriginalUrlExactlyOnce() {
      selectSaved()
      awaitText("First article")
      compose.onNodeWithText("First article").performTouchInput { swipeLeft() }
      val confirmation = context.getString(R.string.confirm_article_delete, first.title)
      awaitMessage(confirmation)
      openFirst()
      awaitMessage(confirmation)
      toolbarBack()
      selectNews()
      awaitMessage(confirmation)
      assertTrue(removed.isEmpty())
      compose.onNodeWithText(context.getString(R.string.action_confirm)).performClick()
      compose.waitUntil(5_000) { removed.size == 1 }
      compose.waitForIdle()
      assertEquals(listOf(first.url), removed)
   }

   @Test fun repeatedArticleVisitsInBothTabsHaveDistinctHosts() {
      search()
      openFirst()
      val firstHost = articleHostTag()
      toolbarBack()
      openFirst()
      val secondHost = articleHostTag()
      assertNotEquals(firstHost, secondHost)
      compose.onNodeWithTag(firstHost).assertDoesNotExist()
      toolbarBack()
      selectSaved()
      openFirst()
      val savedHost = articleHostTag()
      assertNotEquals(firstHost, savedHost)
      assertNotEquals(secondHost, savedHost)
      Espresso.pressBack()
      compose.onNodeWithText(context.getString(R.string.articles_title)).assertIsDisplayed()
      selectNews()
      compose.onNodeWithText("First article").assertIsDisplayed()
      compose.runOnIdle { assertEquals(3, articleEffects.size) }
      assertEquals(1, hostCount())
   }

   @Test fun failedSaveKeepsArticleOpen_andToolbarBackStillCancels() {
      search()
      openFirst()
      compose.runOnIdle { saveFailure = IllegalStateException("Controlled save failure") }
      compose.onNodeWithTag("articleSaveFab").performClick()
      val message = context.getString(R.string.error_article_save)
      awaitMessage(message)
      compose.onNodeWithTag("articleSaveFab").assertIsDisplayed()
      compose.onNodeWithTag("bottomNavigationBar").assertDoesNotExist()
      assertTrue(stored.isEmpty())
      dismissMessage(message)
      toolbarBack()
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
   }

   @Test fun systemBackAtNewsRootFinishesActivity() {
      assertRootBackFinishesActivity()
   }

   @Test fun systemBackAtSavedRootReturnsToNews_thenFinishesActivity() {
      selectSaved()
      compose.onNodeWithText(context.getString(R.string.articles_title)).assertIsDisplayed()
      // Saved is not the start tab: Back at its root returns to News (start
      // tab).
      Espresso.pressBack()
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
      compose.onNodeWithTag("bottomNavigationBar").assertIsDisplayed()
      // Only Back at the start tab's root finishes the activity.
      assertRootBackFinishesActivity()
   }

   private fun assertRootBackFinishesActivity() {
      val activity = generateSequence(rootView.context) {
         (it as? android.content.ContextWrapper)?.baseContext
      }.filterIsInstance<android.app.Activity>().first()
      Espresso.pressBackUnconditionally()
      InstrumentationRegistry.getInstrumentation().waitForIdleSync()
      assertTrue("Back at a root exits without removing the root", activity.isFinishing || activity.isDestroyed)
   }

   private fun articleHostTag(): String {
      assertEquals(1, hostCount())
      return compose.onAllNodes(
         SemanticsMatcher("Article host") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("articleSnackbarHost:") == true
         }, useUnmergedTree = true,
      ).fetchSemanticsNodes().single().config[SemanticsProperties.TestTag]
   }

   @Test fun predictiveBackKeepsMessageAndOneHost_whenCancelledAndCompleted() {
      val edge = ViewCompat.getRootWindowInsets(rootView)
         ?.getInsets(WindowInsetsCompat.Type.systemGestures())?.left ?: 0
      org.junit.Assume.assumeTrue("Gesture navigation is required", edge > 0)
      search()
      openFirst()
      emitArticle(ArticleEffect.ShowError("Predictive message"))
      awaitMessage("Predictive message")
      edgeBack(cancel = true)
      compose.onNodeWithTag("articleSaveFab").assertIsDisplayed()
      awaitMessage("Predictive message")
      edgeBack(cancel = false)
      compose.onNodeWithTag("newsSearchField").assertIsDisplayed()
      awaitMessage("Predictive message")
      assertEquals(1, hostCount())
   }

   @Test fun hostChangeRestartsCurrentMessageTimeout() {
      emitNews(NewsEffect.ShowError("Timeout handoff"))
      awaitMessage("Timeout handoff")
      // Error duration is 10 s; use a saved-article success message for the
      // short timeout.
      dismissMessage("Timeout handoff")
      selectSaved()
      emitSaved(ArticlesEffect.ShowMessage("Short timeout"))
      awaitMessage("Short timeout")
      SystemClock.sleep(2_500)
      selectNews()
      awaitMessage("Short timeout")
      SystemClock.sleep(2_000)
      compose.onNodeWithText("Short timeout").assertIsDisplayed()
      compose.waitUntil(8_000) { compose.onAllNodesWithText("Short timeout").fetchSemanticsNodes().isEmpty() }
   }


   @Test fun loadedPagesAndScrollPositionSurviveArticleAndTabChanges_withoutNewRequests() {
      search()
      val list = compose.onNodeWithTag("newsPagingList")
      list.performScrollToIndex(15)
      compose.waitUntil(10_000) { pageRequests.any { it.second == 2 } }
      compose.waitForIdle()
      list.performScrollToIndex(25)
      compose.onNodeWithText("Paging article 25").assertIsDisplayed()
      val before = compose.onNodeWithText("Paging article 25").getUnclippedBoundsInRoot().top
      val requestsBefore = synchronized(pageRequests) { pageRequests.toList() }
      compose.onNodeWithText("Paging article 25").performClick()
      compose.onNodeWithTag("articleSaveFab").assertIsDisplayed()
      toolbarBack()
      compose.onNodeWithText("Paging article 25").assertIsDisplayed()
      assertEquals(before, compose.onNodeWithText("Paging article 25").getUnclippedBoundsInRoot().top)
      selectSaved()
      awaitText("First article")
      selectNews()
      compose.onNodeWithText("Paging article 25").assertIsDisplayed()
      assertEquals(before, compose.onNodeWithText("Paging article 25").getUnclippedBoundsInRoot().top)
      assertEquals(requestsBefore, synchronized(pageRequests) { pageRequests.toList() })
      assertEquals(1, pagerStarts.get())
   }

   @Test fun failedInitialPageCanBeRetried_andSameQueryCanBeSubmittedAgain() {
      failNextPage.set(1)
      compose.onNodeWithTag("newsSearchField").performTextInput("Kotlin")
      compose.onNodeWithContentDescription(context.getString(R.string.action_search)).performClick()
      Espresso.closeSoftKeyboard()
      awaitText(context.getString(R.string.action_retry))
      compose.onNodeWithText(context.getString(R.string.action_retry)).performClick()
      awaitText("First article")
      assertEquals(listOf("Kotlin" to 1, "Kotlin" to 1), synchronized(pageRequests) { pageRequests.toList() })
      assertEquals(1, pagerStarts.get())
      compose.onNodeWithContentDescription(context.getString(R.string.action_search)).performClick()
      compose.waitUntil(10_000) { pageRequests.size == 3 }
      awaitText("First article")
      assertEquals(2, pagerStarts.get())
      assertEquals("Kotlin" to 1, pageRequests.last())
   }

   private fun search() {
      compose.onNodeWithTag("newsSearchField").performTextInput("Kotlin")
      compose.onNodeWithContentDescription(context.getString(R.string.action_search)).performClick()
      awaitText("First article")
      Espresso.closeSoftKeyboard()
   }
   private fun openFirst() {
      compose.onNodeWithText("First article").performClick()
      compose.onNodeWithText(context.getString(R.string.article_title)).assertIsDisplayed()
      compose.waitForIdle()
   }
   private fun toolbarBack() {
      compose.onNodeWithContentDescription(context.getString(R.string.action_back)).performClick()
      compose.waitForIdle()
   }
   private fun selectSaved() = select(R.string.nav_saved)
   private fun selectNews() = select(R.string.nav_news)
   private fun select(label: Int) {
      compose.onNode(hasText(context.getString(label)) and hasClickAction()).performClick()
      compose.waitForIdle()
   }
   private fun awaitText(value: String) {
      compose.waitUntil(10_000) { compose.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
      compose.waitForIdle()
   }
   private fun awaitMessage(value: String) {
      awaitText(value)
      compose.onNodeWithText(value).assertIsDisplayed()
      assertEquals(1, hostCount())
   }
   private fun dismissMessage(message: String) {
      compose.onNode(
         SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss) and hasAnyDescendant(hasText(message)),
         useUnmergedTree = true,
      ).performSemanticsAction(SemanticsActions.Dismiss) { it() }
   }
   private fun assertStatusInset(title: Int) {
      val status = ViewCompat.getRootWindowInsets(rootView)
         ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
      val titleTop = compose.onNodeWithText(context.getString(title)).fetchSemanticsNode().boundsInRoot.top
      assertTrue(titleTop >= status)
      assertTrue(titleTop < status + 64 * context.resources.displayMetrics.density)
   }
   private fun assertAbove(
      message: String,
      tag: String,
   ) {
      assertTrue(compose.onNodeWithText(message).getUnclippedBoundsInRoot().bottom <
         compose.onNodeWithTag(tag).getUnclippedBoundsInRoot().top)
   }
   private fun hostCount() = compose.onAllNodes(
      SemanticsMatcher("Snackbar host") { node ->
         val tag = node.config.getOrNull(SemanticsProperties.TestTag)
         tag == "newsSnackbarHost" || tag == "articlesSnackbarHost" || tag?.startsWith("articleSnackbarHost:") == true
      }, useUnmergedTree = true,
   ).fetchSemanticsNodes().size
   private fun checkTransition(message: String? = null) {
      repeat(12) {
         compose.mainClock.advanceTimeBy(100)
         assertTrue("At most one host is composed", hostCount() <= 1)
         if (message != null) assertTrue(compose.onAllNodesWithText(message).fetchSemanticsNodes().size <= 1)
      }
      assertEquals(1, hostCount())
   }
   private fun emitNews(effect: NewsEffect) = runBlocking { newsEffects.emit(effect) }
   private fun emitSaved(effect: ArticlesEffect) = runBlocking { savedEffects.emit(effect) }
   private fun emitArticle(effect: ArticleEffect) = runBlocking { articleEffects.last().emit(effect) }

   private fun edgeBack(cancel: Boolean) {
      val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
      val downTime = SystemClock.uptimeMillis()
      val y = rootView.height * 0.4f
      fun send(
         action: Int,
         x: Float,
      ) {
         val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
         event.source = InputDevice.SOURCE_TOUCHSCREEN
         try {
            check(automation.injectInputEvent(event, true))
         }
         finally {
            event.recycle()
         }
      }
      send(action = MotionEvent.ACTION_DOWN, x = 1f)
      for (step in 1..12) {
         SystemClock.sleep(16)
         send(action = MotionEvent.ACTION_MOVE, x = rootView.width * 0.5f * step / 12)
         assertTrue(hostCount() <= 1)
      }
      if (cancel) {
         for (step in 11 downTo 0) {
            SystemClock.sleep(16)
            send(action = MotionEvent.ACTION_MOVE, x = 1f + rootView.width * 0.5f * step / 12)
         }
      }
      send(action = MotionEvent.ACTION_UP, x = if (cancel) 1f else rootView.width * 0.5f)
      automation.waitForIdle(100, 3_000)
      compose.waitForIdle()
   }
}
