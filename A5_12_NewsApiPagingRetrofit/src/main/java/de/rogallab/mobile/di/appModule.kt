package de.rogallab.mobile.di

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.local.IArticleDao
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.remote.INewsWebservice
import de.rogallab.mobile.data.readmodels.NewsReadModel
import de.rogallab.mobile.data.repositories.ArticleRepository
import de.rogallab.mobile.domain.entities.Article
import de.rogallab.mobile.domain.readmodels.INewsReadModel
import de.rogallab.mobile.domain.repositories.IArticleRepository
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

   single<AppTiming> { AppTiming() }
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

   // Retrofit kommt aus Shared. create erzeugt die Implementierung.
   single<INewsWebservice> {
      get<Retrofit>().create(INewsWebservice::class.java)
   }
   single<INewsReadModel> {
      NewsReadModel(
         _newsWebservice = get<INewsWebservice>(),
         _networkExceptionMapper = get<NetworkExceptionMapper>(),
      )
   }

   viewModel {
      NewsViewModel(
         _readModel = get<INewsReadModel>(),
         _strings = get<IStringProvider>(),
         effectDelegate = get<EffectDelegate<NewsEffect>>(newsEffectQualifier),
      )
   }
   viewModel {
      ArticlesViewModel(
         _repository = get<IArticleRepository>(),
         _strings = get<IStringProvider>(),
         effectDelegate = get<EffectDelegate<ArticlesEffect>>(articlesEffectQualifier),
      )
   }
   // AppNavigation übergibt den Artikel. Jeder Visit erhält ein eigenes
   // ViewModel.
   viewModel { parameters ->
      ArticleViewModel(
         article = parameters.get<Article>(),
         _repository = get<IArticleRepository>(),
         strings = get<IStringProvider>(),
         effectDelegate = get<EffectDelegate<ArticleEffect>>(articleEffectQualifier),
      )
   }
}

/*
 * Didaktik
 * Dieses Modul verbindet die Klassen der App. Es zeigt zwei Datenquellen
 * nebeneinander. Room speichert Artikel auf dem Gerät. Der Webservice sucht
 * Artikel im Internet.
 *
 * Use Cases fehlen hier. Suchen, Speichern und Löschen bestehen jeweils aus
 * einem Aufruf. Die ViewModels verwenden Repository und ReadModel deshalb
 * direkt.
 *
 * Lernziele
 * - Sie können zwei Datenquellen in einem Koin-Modul verbinden.
 * - Sie können begründen, wann ein Use Case entfallen darf.
 */
