package de.rogallab.mobile.ui.navigation

import android.app.Application
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Search
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import de.rogallab.mobile.domain.entities.Article
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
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

   @Test fun olderSavedKeysWithoutVisitIdStillRestore() {
      for (allowSave in listOf(true, false)) {
         val payload = """{"article":{"url":"https://example.test/article"},"allowSave":$allowSave}"""
         val restored = Json.decodeFromString<ArticleKey>(payload)

         assertEquals(allowSave, restored.allowSave)
         assertTrue(restored.entryId.isNotBlank())
      }
   }

   @Test fun keysRestoredWithoutVisitIdGetFreshIds() {
      val payload = """{"article":{"url":"https://example.test/article"},"allowSave":true}"""
      val a = Json.decodeFromString<ArticleKey>(payload)
      val b = Json.decodeFromString<ArticleKey>(payload)

      assertNotEquals(a.entryId, b.entryId)
   }

   @Serializable
   private data class PreviousArticleKey(
      val article: Article,
      val allowSave: Boolean,
      val sourceTab: Int,
      val entryId: String,
   )

   @Test fun previousSavedStateWithSourceTabRetainsTheSerializedVisit() {
      val visit = ArticleKey(article = article, allowSave = true)
      val previous = PreviousArticleKey(article = article, allowSave = visit.allowSave, sourceTab = 0, entryId = visit.entryId)
      val saved = encodeToSavedState(previous)
      val restored = decodeFromSavedState<ArticleKey>(saved)
      assertEquals(visit, restored)
   }
}

/*
 * Didaktik und Lernziele
 *
 * News ist die Startseite. Top-Level-Keys werden leer serialisiert und zum
 * selben Objekt. Die URL identifiziert den Artikel, entryId einen konkreten
 * Besuch. Wiederholte Besuche desselben Artikels sind verschiedene Entries.
 * Ein serialisierter Key wird wertgleich wiederhergestellt (gleiche entryId);
 * ältere Keys ohne entryId erhalten beim Wiederherstellen eine neue ID,
 * ältere SavedState-Keys mit sourceTab werden weiterhin gelesen.
 */
