package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.runtime.mutableIntStateOf
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.ui.navigation.comp.AppNavigationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppNavigationStateTest {

   private val article = Article(url = "https://fixture.invalid/article", title = "Fixture")
   private val secondArticle = Article(url = "https://fixture.invalid/second", title = "Second article")

   // Same structure as rememberAppNavigationState, but with plain lists.
   private fun newState(selectedIndex: Int = 0) = AppNavigationState(
      backStacks = topLevelKeys.associateWith { mutableListOf<NavKey>(it) },
      selectedIndexState = mutableIntStateOf(selectedIndex),
   )

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun oldVisitCannotCloseReopenedArticle_andRestoredEqualVisitCanClose() {
      val state = newState()
      val old = ArticleKey(article, allowSave = true)
      state.navigateTo(NewsKey, NewsKey, old)
      state.navigateBack(NewsKey, old)
      val current = ArticleKey(article, allowSave = true)
      state.navigateTo(NewsKey, NewsKey, current)

      assertFalse(state.navigateBack(NewsKey, old, PopReason.SAVE))
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(NewsKey, current), state.backStack)
      assertTrue(state.navigateBack(NewsKey, current.copy()))
   }

   @Test fun equalKeysInDifferentStacksStillRequireTheSelectedOwner() {
      val state = newState()
      val visit = ArticleKey(article, allowSave = true)
      state.navigateTo(NewsKey, NewsKey, visit)
      state.selectTab(ArticlesKey)
      state.navigateTo(ArticlesKey, ArticlesKey, visit.copy())

      assertFalse(state.navigateBack(NewsKey, visit))
      assertEquals(listOf(NewsKey, visit), state.stackFor(NewsKey))
      assertTrue(state.navigateBack(ArticlesKey, visit.copy()))
      assertEquals(listOf(ArticlesKey), state.backStack)
   }

   @kotlinx.serialization.Serializable
   private data class PreviousArticleKey(
      val article: Article,
      val allowSave: Boolean,
      val sourceTab: Int,
      val entryId: String,
   )

   @Test fun previousSavedStateWithSourceTabRetainsTheSerializedVisit() {
      val visit = ArticleKey(article, allowSave = true)
      val previous = PreviousArticleKey(article, visit.allowSave, 0, visit.entryId)
      val saved = androidx.savedstate.serialization.encodeToSavedState(previous)
      val restored = androidx.savedstate.serialization.decodeFromSavedState<ArticleKey>(saved)
      assertEquals(visit, restored)
   }

   @Test fun startsOnFirstTab_withOneRootPerStack() {
      val state = newState()

      assertSame(NewsKey, state.selectedTopLevel)
      assertEquals(listOf(NewsKey), state.backStack)
      topLevelKeys.forEach { assertEquals(listOf(it), state.stackFor(it)) }
   }

   @Test fun restoredIndexSelectsTheSavedTab() {
      val state = newState(selectedIndex = 1)

      assertSame(ArticlesKey, state.selectedTopLevel)
      assertEquals(listOf(ArticlesKey), state.backStack)
   }

   @Test fun tabChangeKeepsTheDetailEntryOfTheOtherStack() {
      val state = newState()
      val visit = ArticleKey(article, allowSave = true)

      state.navigateTo(NewsKey, NewsKey, visit)
      state.selectTab(ArticlesKey)
      assertEquals(listOf(ArticlesKey), state.backStack)

      state.selectTab(NewsKey)
      assertEquals(listOf(NewsKey, visit), state.backStack)
   }

   @Test fun navigationFromACoveredEntryIsIgnored() {
      val state = newState()
      val first = ArticleKey(article, allowSave = true)

      assertTrue(state.navigateTo(NewsKey, NewsKey, first))
      // Second click on the list while the detail is already on top (double click).
      assertFalse(state.navigateTo(NewsKey, NewsKey, ArticleKey(article, allowSave = true)))
      assertEquals(listOf(NewsKey, first), state.backStack)
   }

   @Test fun lateEffectOfOutgoingNewsTab_cannotPushIntoAnyStack() {
      // Regression: select Articles, then a late navigation effect of the News entry arrives.
      val state = newState()
      state.selectTab(ArticlesKey)

      // NewsKey is still top of its own stack, but its tab is no longer selected.
      assertFalse(state.navigateTo(NewsKey, NewsKey, ArticleKey(secondArticle, allowSave = true)))

      assertEquals(listOf(ArticlesKey), state.stackFor(ArticlesKey))
      assertEquals(listOf(NewsKey), state.stackFor(NewsKey))
      // Returning to News shows the list (search), not an article.
      state.selectTab(NewsKey)
      assertEquals(listOf(NewsKey), state.backStack)
   }

   @Test fun outgoingDetailEntry_cannotPopAfterTabChange() {
      val state = newState()
      val visit = ArticleKey(article, allowSave = true)
      state.navigateTo(NewsKey, NewsKey, visit)
      state.selectTab(ArticlesKey)

      assertFalse(state.navigateBack(NewsKey, visit))
      assertEquals(listOf(NewsKey, visit), state.stackFor(NewsKey))
   }

   @Test fun isActiveRequiresSelectedOwnerAndTopOfOwnerStack() {
      val state = newState()
      val visit = ArticleKey(article, allowSave = true)
      state.navigateTo(NewsKey, NewsKey, visit)

      assertTrue(state.isActive(NewsKey, visit))
      assertFalse(state.isActive(NewsKey, NewsKey))      // covered
      assertFalse(state.isActive(ArticlesKey, visit))    // wrong owner

      state.selectTab(ArticlesKey)
      assertFalse(state.isActive(NewsKey, visit))        // owner not selected
      assertTrue(state.isActive(ArticlesKey, ArticlesKey))
   }

   @Test fun navigateBackPopsOnlyTheTopEntry_andStoresThePopReason() {
      val state = newState()
      val first = ArticleKey(article, allowSave = true)
      val second = ArticleKey(article, allowSave = true)
      state.navigateTo(NewsKey, NewsKey, first)
      state.navigateTo(NewsKey, first, second)

      // Covered entry must not pop.
      assertFalse(state.navigateBack(NewsKey, first))
      assertEquals(listOf(NewsKey, first, second), state.backStack)

      assertTrue(state.navigateBack(NewsKey, second, PopReason.SAVE))
      assertEquals(PopReason.SAVE, state.popReason)
      assertEquals(listOf(NewsKey, first), state.backStack)
   }

   @Test fun navigateBackNeverRemovesTheRoot() {
      val state = newState()

      assertFalse(state.navigateBack(NewsKey, NewsKey))
      assertEquals(listOf(NewsKey), state.backStack)
   }

   @Test fun systemBackPopsTheVisibleStack_andReturnsFalseAtTheRoot() {
      val state = newState()
      val visit = ArticleKey(article, allowSave = true)
      state.navigateTo(NewsKey, NewsKey, visit)
      state.navigateBack(NewsKey, visit, PopReason.SAVE)
      state.navigateTo(NewsKey, NewsKey, ArticleKey(article, allowSave = true))

      assertTrue(state.onSystemBack())
      assertEquals(PopReason.CANCEL, state.popReason)
      assertEquals(listOf(NewsKey), state.backStack)

      // At the root the caller finishes the activity.
      assertFalse(state.onSystemBack())
      assertEquals(listOf(NewsKey), state.backStack)
   }

   @Test fun systemBackOnlyAffectsTheSelectedTab() {
      val state = newState()
      val newsVisit = ArticleKey(article, allowSave = true)
      state.navigateTo(NewsKey, NewsKey, newsVisit)
      state.selectTab(ArticlesKey)

      assertFalse(state.onSystemBack())
      assertEquals(listOf(NewsKey, newsVisit), state.stackFor(NewsKey))
   }

   @Test fun tabChangeIsLogged_withTheStackOfTheNewTab() {
      val state = newState()

      state.selectTab(ArticlesKey)

      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("select tab: ArticlesKey") && it.contains("stack(1)") })
   }
}

/*
 * Didaktik und Lernziele
 *
 * AppNavigationState wird ohne Compose-UI, Koin und ViewModels getestet.
 * Statt rememberNavBackStack und rememberSaveable genügen einfache Listen
 * und ein MutableIntState. Geprüft werden Tabwechsel mit erhaltenen Stacks,
 * Besitzer-Tab und Stack-Ende als Guard (auch für späte Effekte eines
 * ausgehenden Tabs), PopReason, Root-Schutz und System-Zurück.
 */
