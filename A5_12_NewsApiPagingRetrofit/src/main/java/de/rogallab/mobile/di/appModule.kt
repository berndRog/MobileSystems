package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import coil3.ImageLoader
import coil3.SingletonImageLoader
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.local.IArticleDao
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.repositories.ArticleRepository
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.domain.IArticleRepository
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.article.ArticleEffect
import de.rogallab.mobile.ui.article.ArticleViewModel
import de.rogallab.mobile.ui.articles.ArticlesEffect
import de.rogallab.mobile.ui.articles.ArticlesViewModel
import de.rogallab.mobile.ui.news.NewsEffect
import de.rogallab.mobile.ui.news.NewsViewModel
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit

fun appModule(): Module = module {

   single { AppTiming() }
   // Local persistence -------------------------------------------------------
   single<AppDatabase> {
      Room.databaseBuilder<AppDatabase>(
         context = androidContext(),
         name = Globals.databaseName,
      )
         .setDriver(BundledSQLiteDriver())
         .setQueryCoroutineContext(Dispatchers.IO)
         .build()
   }
   single<IArticleDao> {
      get<AppDatabase>().createArticleDao()
   }
   single<IArticleRepository> {
      ArticleRepository(get<IArticleDao>())
   }

   // Remote news access ------------------------------------------------------
   // Retrofit and the technical error mapper are provided by Shared.networkModule.
   single<INewsWebservice> {
      get<Retrofit>().create(INewsWebservice::class.java)
   }
   single<INewsReadModel> {
      NewsReadModel(
         _newsWebservice = get<INewsWebservice>(),
         _networkExceptionMapper = get<NetworkExceptionMapper>())
   }

   // Coil Image Cache -------------------------------------------------------
   single<ImageLoader> { SingletonImageLoader.get(androidContext()) }

   // Presentation layer ------------------------------------------------------
   viewModel {
      NewsViewModel(
         _newsReadModel = get<INewsReadModel>(),
         _stringProvider = get<IStringProvider>(),
         _effectDelegate = get<EffectDelegate<NewsEffect>>(newsEffectQualifier),
      )
   }
   viewModel {
      ArticlesViewModel(
         _articleRepository = get<IArticleRepository>(),
         _stringProvider = get<IStringProvider>(),
         _timing = get<AppTiming>(),
         _effectDelegate = get<EffectDelegate<ArticlesEffect>>(articlesEffectQualifier),
      )
   }
   viewModel { parameters ->
      ArticleViewModel(
         article = parameters.get(),
         _articleRepository = get<IArticleRepository>(),
         _stringProvider = get<IStringProvider>(),
         _timing = get(),
         _effectDelegate = get<EffectDelegate<ArticleEffect>>(articleEffectQualifier),
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Das Koin-Modul ist der Composition Root von A5_12 (News Paging). Es verbindet Room für
 *   gespeicherte Artikel mit Webservice und ReadModel für die REST-Suche.
 *   Retrofit, OkHttp, Json und NetworkExceptionMapper kommen aus Shared.
 *
 * - ViewModels erhalten ReadModel- und lokale Repository-Ports, StringProvider und
 *   EffectDelegate. Konkrete DAO-, Retrofit- und OkHttp-Typen bleiben in der
 *   Data-/DI-Schicht.
 *
 * - Use Cases werden bewusst nicht registriert: Jede Aktion delegiert derzeit
 *   an genau einen Lese- oder Schreibport, ohne zusätzliche Anwendungslogik.
 *   Damit zeigt A5_12 (News Paging) zugleich, dass Use Cases kein Selbstzweck sind.
 *
 * Lernziele:
 *
 * - Lokale und entfernte Infrastruktur mit Dependency Injection zusammensetzen.
 * - Abhängigkeiten an Ports statt an konkrete Implementierungen übergeben.
 * - Architekturbausteine nur bei einem erkennbaren Verantwortungsgewinn einsetzen.
 */
