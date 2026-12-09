package de.rogallab.mobile.ui.navigation

import de.rogallab.mobile.domain.entities.Article
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NavigationKeysTest {
   private val article = Article(url = "https://example.test/article", title = "Same article")

   @Test fun repeatedVisitsAndDifferentTabsHaveDifferentEntryIdentity() {
      val first = ArticleKey(article, true, sourceTab = 0)
      val second = ArticleKey(article, true, sourceTab = 0)
      val saved = ArticleKey(article, false, sourceTab = 1)
      assertNotEquals(first, second)
      assertNotEquals(first.entryId, second.entryId)
      assertNotEquals(first, saved)
      assertEquals(first.article, second.article)
   }

   @Test fun olderSavedKeysWithoutOriginOrVisitIdStillRestore() {
      for (allowSave in listOf(true, false)) {
         val payload = """{"article":{"url":"https://example.test/article"},"allowSave":$allowSave}"""
         val restored = Json.decodeFromString<ArticleKey>(payload)
         assertEquals(if (allowSave) 0 else 1, restored.sourceTab)
         org.junit.Assert.assertTrue(restored.entryId.isNotBlank())
      }
   }

   @Test fun serializedVisitRestoresItsIdentityAndOrigin() {
      val key = ArticleKey(article, true, sourceTab = 0)
      val restored = Json.decodeFromString<ArticleKey>(Json.encodeToString(key))
      assertEquals(key, restored)
      assertEquals(key.entryId, restored.entryId)
      assertEquals(0, restored.sourceTab)
   }
}
