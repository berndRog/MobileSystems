package de.rogallab.mobile.ui.navigation

import android.app.Application
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.ui.navigation.comp.add
import de.rogallab.mobile.ui.navigation.comp.remove
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BackStackOperationsTest {
   private val article = Article(url = "https://fixture.invalid/article", title = "Fixture")

   @Test fun pushAndPopTargetOnlyTheSourceStack_andKeepBothRoots() {
      val news = mutableListOf<androidx.navigation3.runtime.NavKey>(NewsKey)
      val saved = mutableListOf<androidx.navigation3.runtime.NavKey>(ArticlesKey)
      val newsVisit = ArticleKey(article, true, sourceTab = 0)
      val savedVisit = ArticleKey(article, false, sourceTab = 1)
      add(newsVisit, news)
      add(savedVisit, saved)
      remove(news)
      assertEquals(listOf(NewsKey), news)
      assertEquals(listOf(ArticlesKey, savedVisit), saved)
      remove(news)
      remove(saved)
      remove(saved)
      assertEquals(listOf(NewsKey), news)
      assertEquals(listOf(ArticlesKey), saved)
   }

   @Test fun repeatedVisitsPopIndependently_andAnEqualRestoredKeyKeepsIdentity() {
      val stack = mutableListOf<androidx.navigation3.runtime.NavKey>(NewsKey)
      val first = ArticleKey(article, true, sourceTab = 0)
      val second = ArticleKey(article, true, sourceTab = 0)
      add(first, stack)
      add(second, stack)
      assertNotEquals(first.entryId, second.entryId)
      remove(stack)
      assertEquals(first.copy(), stack.last())
      remove(stack)
      assertEquals(listOf(NewsKey), stack)
   }

   @Test fun loggingRecordsPushPopAndIgnoredRoot_withTheResultingStack() {
      ShadowLog.clear()
      val stack = mutableListOf<androidx.navigation3.runtime.NavKey>(NewsKey)
      val visit = ArticleKey(article, true, sourceTab = 0)
      add(visit, stack)
      remove(stack)
      remove(stack)
      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("add:") && it.contains(visit.entryId) && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop:") && it.contains(visit.entryId) && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("pop ignored - root remains") && it.contains("stack(1)") })
   }
}
