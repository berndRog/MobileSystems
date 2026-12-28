package de.rogallab.mobile.data.local

import android.app.Application
import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.dtos.ArticleRoomDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ArticleDaoTest {
   private lateinit var _database: AppDatabase
   private lateinit var _dao: IArticleDao
   private val _article = ArticleRoomDto(
      "https://example.test/article", "News", null, "Original", null, null,
      "2026-01-01T12:00:00Z", null,
   )

   @Before
   fun setUp() {
      _database = Room.inMemoryDatabaseBuilder(
         ApplicationProvider.getApplicationContext<android.content.Context>(),
         AppDatabase::class.java,
      ).setDriver(AndroidSQLiteDriver()).build()
      _dao = _database.createArticleDao()
   }

   @After
   fun tearDown() {
      _database.close()
   }

   @Test
   fun save_returnsSQLiteRowIdAndPreservesUrl() = runTest {
      val rowId: Long = _dao.save(_article)

      assertTrue(rowId > 0L)
      _database.useReaderConnection { connection ->
         connection.usePrepared("SELECT rowid FROM Article WHERE url = ?") { statement ->
            statement.bindText(1, _article.url)
            assertTrue(statement.step())
            assertEquals(rowId, statement.getLong(0))
         }
      }
      assertEquals(listOf(_article), _dao.observeAll().first())
   }

   @Test
   fun save_existingUrl_replacesArticleAndReturnsValidRowId() = runTest {
      _dao.save(_article)
      val changed = _article.copy(title = "Changed")

      assertTrue(_dao.save(changed) > 0L)
      assertEquals(listOf(changed), _dao.observeAll().first())
   }

   @Test
   fun remove_existingUrl_returnsOneAndRemovesArticle() = runTest {
      _dao.save(_article)

      assertEquals(1, _dao.remove(_article.url))
      assertTrue(_dao.observeAll().first().isEmpty())
   }

   @Test
   fun remove_missingUrl_returnsZero() = runTest {
      assertEquals(0, _dao.remove(_article.url))
   }
}
