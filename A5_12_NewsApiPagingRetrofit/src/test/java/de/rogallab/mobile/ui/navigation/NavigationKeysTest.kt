package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.domain.entities.Article
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationKeysTest {

   private val article = Article(url = "https://example.test/article", title = "Same article")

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
}

/*
 * Didaktik und Lernziele
 *
 * Die URL identifiziert den Artikel, entryId einen konkreten Besuch.
 * Wiederholte Besuche desselben Artikels sind verschiedene Entries.
 * Ein serialisierter Key wird wertgleich wiederhergestellt (gleiche entryId);
 * ältere Keys ohne entryId erhalten beim Wiederherstellen eine neue ID.
 */
