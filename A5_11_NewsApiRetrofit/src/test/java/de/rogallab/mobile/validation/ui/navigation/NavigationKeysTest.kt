package de.rogallab.mobile.validation.ui.navigation

import android.app.Application
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Search
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.ui.navigation.ArticleKey
import de.rogallab.mobile.ui.navigation.ArticlesKey
import de.rogallab.mobile.ui.navigation.NewsKey
import de.rogallab.mobile.ui.navigation.topLevelKeys
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Prüft die App-Keys von A5_11 und die Wiederherstellung ihrer Visit-Identität.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationKeysTest {

   private val article = Article(url = "https://example.test/article", title = "Same article")

   @Test fun configuredLabelsAndIconsRemainDistinctAndUsable() {
      org.junit.Assert.assertEquals(topLevelKeys.size, topLevelKeys.map { it.labelRes }.toSet().size)
      topLevelKeys.forEach { key ->
         org.junit.Assert.assertTrue(key.icon.defaultWidth.value > 0)
         org.junit.Assert.assertTrue(key.icon.defaultHeight.value > 0)
      }
   }

   @Test fun newsIsTheStartTab_followedBySavedArticles_withTheExpectedIcons() {
      assertEquals(listOf(NewsKey, ArticlesKey), topLevelKeys)
      assertEquals(Icons.Filled.Search, NewsKey.icon)
      assertEquals(Icons.Filled.Bookmarks, ArticlesKey.icon)
   }

   @Test fun topLevelKeysSerializeWithoutUiData_andRestoreToTheSameObject() {
      val json = Json.encodeToString(NewsKey.serializer(), NewsKey)
      // Icons und Labels werden über Getter bereitgestellt
      // und nicht mit den Keys serialisiert.
      assertEquals("{}", json)
      assertEquals("{}", Json.encodeToString(ArticlesKey.serializer(), ArticlesKey))
      assertSame(NewsKey, Json.decodeFromString(NewsKey.serializer(), json))
      assertSame(ArticlesKey, Json.decodeFromString(ArticlesKey.serializer(), "{}"))
   }

   @Test fun repeatedVisitsAndDifferentListsHaveDifferentEntryIdentity() {
      val first = ArticleKey(article = article, allowSave = true)
      val second = ArticleKey(article = article, allowSave = true)
      val saved = ArticleKey(article = article, allowSave = false)

      assertNotEquals(first, second)
      assertNotEquals(first.entryId, second.entryId)
      assertNotEquals(first, saved)
      // Wiederholte Visits können denselben Artikel enthalten.
      assertEquals(first.article, second.article)
   }

   @Test fun serializedVisitRestoresItsIdentity() {
      val key = ArticleKey(article = article, allowSave = true)
      val restored = Json.decodeFromString<ArticleKey>(Json.encodeToString(key))

      assertEquals(key, restored)
      assertEquals(key.entryId, restored.entryId)
      assertEquals(key.allowSave, restored.allowSave)
   }
}

/*
 * Didaktik und Lernziele
 *
 * News ist die Startseite. Top-Level-Keys werden leer serialisiert und zum
 * selben Objekt. Die URL identifiziert den Artikel, entryId einen konkreten
 * Besuch. Wiederholte Besuche desselben Artikels sind verschiedene Entries.
 * Ein serialisierter Key wird wertgleich wiederhergestellt (gleiche entryId).
 */
