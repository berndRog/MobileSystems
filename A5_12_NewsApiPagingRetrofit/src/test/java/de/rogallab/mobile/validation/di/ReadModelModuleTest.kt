package de.rogallab.mobile.validation.di

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.paging.testing.asSnapshot
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.local.IArticleDao
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.domain.repositories.IArticleRepository
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.shared.data.network.ConnectionChecker
import de.rogallab.mobile.shared.data.network.ConnectionPolicy
import de.rogallab.mobile.shared.di.networkModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.testing.FakeArticleDao
import de.rogallab.mobile.testing.FakeNewsWebservice
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.news.NewsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ReadModelModuleTest {
   @get:Rule val mainDispatcherRule = MainDispatcherRule()

   @Test fun productionModules_resolveReadModelAndAllFeatureViewModels() = runTest {
      val web = FakeNewsWebservice()
      val app = koinApplication {
         allowOverride(true)
         androidContext(ApplicationProvider.getApplicationContext<Application>())
         modules(
            networkModule(Globals.baseUrl, isDebug = false, connectionPolicy = ConnectionPolicy.NONE),
            appModule(), effectModule(), utilitiesModule(),
            // The test replaces the data sources. All other bindings are the
            // production ones.
            module {
               single<INewsWebservice> { web }
               single<IArticleDao> { FakeArticleDao() }
            },
         )
      }
      val store = ViewModelStore()
      try {
         // newsapi.org needs validated internet access.
         assertEquals(ConnectionPolicy.INTERNET, ConnectionChecker.policyFor(Globals.baseUrl))
         val readModel = app.koin.get<INewsReadModel>()
         assertTrue(readModel is NewsReadModel)
         assertSame(readModel, app.koin.get<INewsReadModel>())
         assertTrue(readModel.searchPaged("  kotlin  ").asSnapshot().isEmpty())
         assertEquals("kotlin", web.requests.single().searchText)
         assertNotNull(app.koin.get<IArticleRepository>())
         store.put("news", app.koin.get<NewsViewModel>())
         store.put("saved", app.koin.get<ArticlesViewModel>())
         val article = Article(url = "https://example.test/a", title = "News")
         val detail = app.koin.get<ArticleViewModel> { parametersOf(article) }
         store.put("detail", detail)
         assertEquals(article, detail.article)
      }
      finally {
         store.clear()
         app.close()
      }
   }
}
