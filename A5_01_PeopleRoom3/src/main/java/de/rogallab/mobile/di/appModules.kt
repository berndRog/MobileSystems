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
   single { AppTiming() }
   single<CoroutineContext>(named("dispatcherIo")) { dispatcherIo }
   single<CoroutineDispatcher>(named("dispatcherIo")) {
      // Room erwartet einen CoroutineContext. Das ReadModel braucht daraus
      // nur den Dispatcher.
      requireNotNull(
         get<CoroutineContext>(named("dispatcherIo"))[ContinuationInterceptor]
            as? CoroutineDispatcher,
      )
   }
   single { Seed(_imageFileStorage = get()) }
   single { SeedDatabase(_seed = get()) }
   single<AppDatabase> {
      Room.databaseBuilder<AppDatabase>(context = androidContext(), name = Globals.databaseName)
         .setDriver(BundledSQLiteDriver())
         .setQueryCoroutineContext(get<CoroutineContext>(named("dispatcherIo")))
         .addCallback(get<SeedDatabase>())
         .build()
   }
   single<IPersonDao> { get<AppDatabase>().personDao() }
   single<IPersonRepository> { PersonRepository(_personDao = get()) }
   single<IPersonReadModel> {
      PersonReadModel(
         _personDao = get(),
         _dispatcherIo = get(named("dispatcherIo")),
      )
   }
   single { PersonValidator(context = androidContext()) }
   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get(),
         _storage = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
         _timing = get(),
      )
   }
   viewModel {
      PeopleViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
         _timing = get(),
      )
   }
}
