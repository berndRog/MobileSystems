package de.rogallab.mobile.validation.data.repositories

import de.rogallab.mobile.data.local.IArticleDao
import de.rogallab.mobile.data.local.dtos.ArticleRoomDto
import de.rogallab.mobile.data.repositories.ArticleRepository
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.testing.FakeArticleDao
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ArticleRepositoryValidationTest {

   private val _article = Article(
      url = "https://example.test/article",
      sourceName = "Example News",
      author = "Ada",
      title = "Kotlin News",
      publishedAt = "2026-09-23T10:00:00Z",
   )

   @Test
   fun observeAll_daoFailure_emitsFailure() = runTest {
      val failure = IllegalStateException("observe failed")
      val dao = FakeArticleDao().apply { observeFailure = failure }

      val result = ArticleRepository(dao).observeAll().first()

      assertTrue(result.isFailure)
      assertEquals(failure, result.exceptionOrNull())
   }

   @Test
   fun save_daoFailure_returnsFailure() = runTest {
      val failure = IllegalStateException("save failed")
      val dao = FakeArticleDao().apply { saveFailure = failure }

      val result = ArticleRepository(dao).save(_article)

      assertTrue(result.isFailure)
      assertEquals(failure, result.exceptionOrNull())
   }

   @Test
   fun remove_daoFailure_returnsFailure() = runTest {
      val failure = IllegalStateException("remove failed")
      val dao = FakeArticleDao().apply { removeFailure = failure }

      val result = ArticleRepository(dao).remove(_article.url)

      assertTrue(result.isFailure)
      assertEquals(failure, result.exceptionOrNull())
   }

   @Test
   fun saveAndRemove_rethrowCancellation() = runTest {
      val cancellation = CancellationException("write cancelled")
      val dao = FakeArticleDao().apply {
         saveFailure = cancellation
         removeFailure = cancellation
      }
      val repository = ArticleRepository(dao)
      val operations: List<suspend () -> Result<Unit>> = listOf(
         { repository.save(_article) },
         { repository.remove(_article.url) },
      )
      for (operation in operations) {
         try {
            operation()
            fail("CancellationException must propagate")
         }
         catch (cancelled: CancellationException) {
            assertSame(cancellation, cancelled)
         }
      }
   }

   @Test
   fun save_replacesExistingArticleSuccessfully() = runTest {
      val dao = FakeArticleDao()
      val repository = ArticleRepository(dao)
      repository.save(_article).getOrThrow()
      repository.save(_article.copy(title = "Updated")).getOrThrow()
      assertEquals(listOf(_article.copy(title = "Updated")), repository.observeAll().first().getOrThrow())
   }

   @Test
   fun observeAll_rethrowsCancellation() = runTest {
      val cancellation = CancellationException("observe cancelled")
      val dao = object : IArticleDao by FakeArticleDao() {
         override fun observeAll() = flow<List<ArticleRoomDto>> { throw cancellation }
      }
      try {
         ArticleRepository(dao).observeAll().first()
         fail("CancellationException must propagate")
      }
      catch (cancelled: CancellationException) {
         assertSame(cancellation, cancelled)
      }
   }
}
