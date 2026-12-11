package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.ui.navigation.comp.add
import de.rogallab.mobile.ui.navigation.comp.remove
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BackStackOperationsTest {

   private val article = Article(url = "https://fixture.invalid/article", title = "Fixture")
   private val otherArticle = Article(url = "https://fixture.invalid/other", title = "Other")

   // Same construction as AppNavigation: one stack per top-level key, starting with that key.
   private fun stackFor(root: TopLevelKey): MutableList<NavKey> = mutableListOf(root)

   @Before fun clearLogs() = ShadowLog.clear()

   @Test fun everyTopLevelStackStartsWithItsOwnKey() {
      val stacks = topLevelKeys.associateWith { stackFor(it) }
      stacks.forEach { (key, stack) -> assertEquals(listOf(key), stack) }
   }

   @Test fun pushAndPopTargetOnlyTheGivenStack_andKeepBothRoots() {
      val news = stackFor(NewsKey)
      val saved = stackFor(ArticlesKey)
      val newsVisit = ArticleKey(article = article, allowSave = true)
      val savedVisit = ArticleKey(article = article, allowSave = false)

      add(destination = newsVisit, backStack = news)
      add(destination = savedVisit, backStack = saved)
      remove(news)
      assertEquals(listOf(NewsKey), news)
      assertEquals(listOf(ArticlesKey, savedVisit), saved)

      remove(news)
      remove(saved)
      remove(saved)
      assertEquals(listOf(NewsKey), news)
      assertEquals(listOf(ArticlesKey), saved)
   }

   @Test fun nestedVisitsPopInReverseOrder() {
      val stack = stackFor(NewsKey)
      val first = ArticleKey(article = article, allowSave = true)
      val second = ArticleKey(article = otherArticle, allowSave = true)

      add(destination = first, backStack = stack)
      add(destination = second, backStack = stack)
      assertEquals(listOf(NewsKey, first, second), stack)

      remove(stack)
      assertEquals(first, stack.last())
      remove(stack)
      assertEquals(listOf(NewsKey), stack)
   }

   @Test fun repeatedVisitsPopIndependently_andAnEqualRestoredKeyKeepsIdentity() {
      val stack = stackFor(NewsKey)
      val first = ArticleKey(article = article, allowSave = true)
      val second = ArticleKey(article = article, allowSave = true)

      add(destination = first, backStack = stack)
      add(destination = second, backStack = stack)
      assertNotEquals(first.entryId, second.entryId)
      assertNotEquals(first, second)

      remove(stack)
      // A value-equal copy (as after state restoration) is the same entry.
      assertEquals(first.copy(), stack.last())
      remove(stack)
      assertEquals(listOf(NewsKey), stack)
   }

   @Test fun loggingRecordsPushPopAndIgnoredRoot_withTheResultingStack() {
      val stack = stackFor(NewsKey)
      val visit = ArticleKey(article = article, allowSave = true)

      add(destination = visit, backStack = stack)
      remove(stack)
      remove(stack)

      val logs = ShadowLog.getLogsForTag("<-AppNavigation").map { it.msg }
      assertTrue(logs.any { it.contains("add:") && it.contains(visit.entryId) && it.contains("stack(2)") })
      assertTrue(logs.any { it.contains("pop:") && it.contains(visit.entryId) && it.contains("stack(1)") })
      assertTrue(logs.any { it.contains("pop ignored - root remains") && it.contains("stack(1)") })
   }
}

/*
 * Didaktik und Lernziele
 *
 * Die Backstack-Funktionen werden ohne Compose an einfachen Listen getestet.
 * Jeder Stack beginnt mit seinem TopLevelKey; der Root wird nie entfernt.
 * entryId unterscheidet wiederholte Besuche, Wertgleichheit hält die Identität.
 * Robolectric stellt über ShadowLog die Logcat-Ausgabe für Assertions bereit.
 */
