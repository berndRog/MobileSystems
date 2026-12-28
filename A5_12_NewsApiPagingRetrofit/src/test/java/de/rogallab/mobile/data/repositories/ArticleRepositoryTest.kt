package de.rogallab.mobile.data.repositories

import de.rogallab.mobile.data.local.dtos.ArticleRoomDto
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.testing.FakeArticleDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleRepositoryTest {

   private val _article = Article(
      url = "https://example.test/article",
      sourceName = "Example News",
      author = "Ada",
      title = "Kotlin News",
      publishedAt = "2026-09-23T10:00:00Z",
   )

   @Test
   fun observeAll_mapsDtosToDomainArticles() = runTest {
      val dao = FakeArticleDao(
         listOf(
            ArticleRoomDto(
               url = _article.url,
               sourceName = _article.sourceName,
               author = _article.author,
               title = _article.title,
               description = null,
               content = null,
               publishedAt = _article.publishedAt,
               imageUrl = null,
            )
         )
      )

      val result = ArticleRepository(dao).observeAll().first()

      assertEquals(listOf(_article), result.getOrThrow())
   }

   @Test
   fun save_mapsArticleAndDelegatesToDao() = runTest {
      val dao = FakeArticleDao()

      val result = ArticleRepository(dao).save(_article)

      assertEquals(Unit, result.getOrThrow())
      assertEquals(_article.url, dao.saved.single().url)
      assertEquals(_article.title, dao.saved.single().title)
   }

   @Test
   fun remove_delegatesUrlToDao() = runTest {
      val dao = FakeArticleDao()

      val repository = ArticleRepository(dao)
      repository.save(_article).getOrThrow()
      val result = repository.remove(_article.url)

      assertEquals(Unit, result.getOrThrow())
      assertEquals(listOf(_article.url), dao.removedUrls)
   }
}
