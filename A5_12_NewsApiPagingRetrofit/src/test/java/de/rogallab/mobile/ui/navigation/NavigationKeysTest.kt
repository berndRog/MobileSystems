package de.rogallab.mobile.ui.navigation

import android.app.Application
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

/** App-specific keys of the News apps (A5_11, A5_12). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NavigationKeysTest {

   private val article = Article(url = "https://example.test/article", title = "Same article")

   @Test fun newsIsTheStartTab_followedBySavedArticles() {
      assertEquals(listOf(NewsKey, ArticlesKey), topLevelKeys)
   }

   @Test fun topLevelKeysSerializeWithoutUiData_andRestoreToTheSameObject() {
      val json = Json.encodeToString(NewsKey.serializer(), NewsKey)
      // Icons and labels are getters without backing fields: nothing is serialized.
      assertEquals("{}", json)
      assertSame(NewsKey, Json.decodeFromString(NewsKey.serializer(), json))
      assertSame(ArticlesKey, Json.decodeFromString(ArticlesKey.serializer(), "{}"))
   }

   @Test fun repeatedVisitsAndDifferentListsHaveDifferentEntryIdentity() {
      val first = ArticleKey(article, allowSave = true)
      val second = ArticleKey(article, allowSave = true)
      val saved = ArticleKey(article, allowSave = false)

      assertNotEquals(first, second)
      assertNotEquals(first.entryId, second.entryId)
      assertNotEquals(first, saved)
      // Domain identity (the article) stays the same.
      assertEquals(first.article, second.article)
   }

   @Test fun serializedVisitRestoresItsIdentity() {
      val key = ArticleKey(article, allowSave = true)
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
      val visit = ArticleKey(article, allowSave = true)
      val previous = PreviousArticleKey(article, visit.allowSave, 0, visit.entryId)
      val saved = encodeToSavedState(previous)
      val restored = decodeFromSavedState<ArticleKey>(saved)
      assertEquals(visit, restored)
   }
}

/*
 * Didaktik und Lernziele
 *
 * News ist die Startseite. Top-Level-Keys werden leer serialisiert und zum selben Objekt.
 * Die URL identifiziert den Artikel, entryId einen konkreten Besuch.
 * Wiederholte Besuche desselben Artikels sind verschiedene Entries.
 * Ein serialisierter Key wird wertgleich wiederhergestellt (gleiche entryId);
 * ältere Keys ohne entryId erhalten beim Wiederherstellen eine neue ID, ältere
 * SavedState-Keys mit sourceTab werden weiterhin gelesen.
 */
