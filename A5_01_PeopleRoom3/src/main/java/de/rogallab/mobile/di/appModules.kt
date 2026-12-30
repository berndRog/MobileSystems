package de.rogallab.mobile.di

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.local.Seed
import de.rogallab.mobile.data.local.SeedDatabase
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext

fun appModule(dispatcherIo: CoroutineContext = Dispatchers.IO): Module = module {

   single<AppTiming> { AppTiming() }

   single<CoroutineContext>(named("dispatcherIo")) { dispatcherIo }
   single<CoroutineDispatcher>(named("dispatcherIo")) {
      // Room erwartet einen CoroutineContext. Das ReadModel braucht daraus
      // nur den Dispatcher.
      requireNotNull(
         get<CoroutineContext>(named("dispatcherIo"))[ContinuationInterceptor]
            as? CoroutineDispatcher,
      )
   }

   single<Seed> { Seed(_imageFileStorage = get<IImageFileStorage>()) }
   single<SeedDatabase> { SeedDatabase(_seed = get<Seed>()) }

   single<AppDatabase> {
      Room.databaseBuilder<AppDatabase>(context = androidContext(), name = Globals.databaseName)
         .setDriver(BundledSQLiteDriver())
         .setQueryCoroutineContext(get<CoroutineContext>(named("dispatcherIo")))
         .addCallback(get<SeedDatabase>())
         .build()
   }
   single<IPersonDao> { get<AppDatabase>().personDao() }

   single<IPersonRepository> { PersonRepository(_personDao = get<IPersonDao>()) }

   single<IPersonReadModel> {
      PersonReadModel(
         _personDao = get<IPersonDao>(),
         _dispatcherIo = get<CoroutineDispatcher>(named("dispatcherIo")),
      )
   }
   single<PersonValidator> { PersonValidator(context = androidContext()) }
   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get<IPersonRepository>(),
         _storage = get<IImageFileStorage>(),
         _strings = get<IStringProvider>(),
         _validator = get<PersonValidator>(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
         _timing = get<AppTiming>(),
      )
   }
   viewModel {
      PeopleViewModel(
         _readModel = get<IPersonReadModel>(),
         _repository = get<IPersonRepository>(),
         _strings = get<IStringProvider>(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
         _timing = get<AppTiming>(),
      )
   }
}
