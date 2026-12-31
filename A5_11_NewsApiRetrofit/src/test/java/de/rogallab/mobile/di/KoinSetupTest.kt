package de.rogallab.mobile.di

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.BuildConfig
import de.rogallab.mobile.Globals
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.shared.data.network.ApiKeyInterceptor
import de.rogallab.mobile.shared.di.networkModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.news.NewsViewModel
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class KoinSetupTest {
   // Keep ViewModel jobs queued so resolution does not read data.
   @get:Rule val mainDispatcherRule = MainDispatcherRule()
   private val _viewModels = ViewModelStore()
   private lateinit var _koin: Koin

   @Before
   fun setUp() {
      val application = ApplicationProvider.getApplicationContext<Application>()
      _koin = startKoin {
         androidContext(application)
         // Keep this module list in sync with MainApplication.
         modules(
            networkModule(
               baseUrl = Globals.baseUrl,
               isDebug = BuildConfig.DEBUG,
               additionalInterceptors = listOf(ApiKeyInterceptor(BuildConfig.NEWS_API_KEY)),
            ),
         )
         modules(appModule())
         modules(effectModule())
         modules(utilitiesModule())
      }.koin
   }

   @After
   fun tearDown() {
      _viewModels.clear()
      stopKoin()
   }

   @Test
   fun allViewModelsResolve() {
      _viewModels.put("news", _koin.get<NewsViewModel>())
      _viewModels.put("articles", _koin.get<ArticlesViewModel>())
      val article = Article(url = "https://example.test/article", title = "News")
      _viewModels.put("article", _koin.get<ArticleViewModel> { parametersOf(article) })
   }

   @Test
   fun appEntryDefinitionsResolve() {
      assertNotNull(_koin.get<AppTiming>())
   }
}
