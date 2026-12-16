package de.rogallab.mobile.validation.ui.news

import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.news.NewsEffect
import de.rogallab.mobile.ui.news.NewsIntent
import de.rogallab.mobile.ui.news.NewsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NewsEffectIntegrationTest {
   @Test fun blankSearchNavigationAndSearchFailure_useRealAndroidResources() = runBlocking {
      val context = ApplicationProvider.getApplicationContext<android.content.Context>()
      val readModel = object : INewsReadModel {
         override suspend fun search(searchText: String, page: Int): Result<List<Article>> =
            Result.failure(IllegalStateException("Controlled search failure"))
      }
      val store = ViewModelStore()
      try {
         val vm = withContext(Dispatchers.Main) {
            NewsViewModel(readModel, StringProvider(context), EffectDelegate()).also {
               store.put("news", it)
               it.onIntent(NewsIntent.Search)
            }
         }
         withTimeout(5_000) {
            assertEquals(NewsEffect.ShowError(context.getString(R.string.error_search_required)), vm.effects.first())
            val article = Article(url = "https://example.test/article", title = "Controlled article")
            withContext(Dispatchers.Main) { vm.onIntent(NewsIntent.Detail(article)) }
            assertEquals(NewsEffect.NavigateToArticle(article), vm.effects.first())
            // Ein Fake des ReadModel löst den Fehler ohne API-Key
            // oder Netzwerkzugriff aus.
            withContext(Dispatchers.Main) {
               vm.onIntent(NewsIntent.SearchTextChanged("Kotlin"))
               vm.onIntent(NewsIntent.Search)
            }
            // A search failure is part of the UiState, not an Effect.
            val failed = vm.stateFlow.first { it.loadFailure != null }
            assertEquals(context.getString(R.string.error_news_load), failed.loadFailure)
         }
      }
      finally {
         withContext(Dispatchers.Main) { store.clear() }
      }
   }
}
