package de.rogallab.mobile.di

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.ICarDao
import de.rogallab.mobile.data.IPersonDao
import de.rogallab.mobile.data.ITDriveDao
import de.rogallab.mobile.data.local.Seed
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.SeedDatabase
import de.rogallab.mobile.data.readmodels.CarReadModel
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.data.readmodels.TDriveReadModel
import de.rogallab.mobile.data.repositories.CarRepository
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.data.repositories.TDriveRepository
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.domain.usecases.TDriveUcSave
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.cars.create_update.CarEffect
import de.rogallab.mobile.ui.cars.create_update.CarValidator
import de.rogallab.mobile.ui.cars.create_update.CarViewModel
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.tdrives.create_update.TDriveEffect
import de.rogallab.mobile.ui.tdrives.create_update.TDriveValidator
import de.rogallab.mobile.ui.tdrives.create_update.TDriveViewModel
import de.rogallab.mobile.ui.tdrives.list.TDrivesEffect
import de.rogallab.mobile.ui.tdrives.list.TDrivesViewModel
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
      // Room erwartet einen CoroutineContext. Die ReadModels brauchen daraus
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

   single<ICarDao> { get<AppDatabase>().carDao() }
   single<ICarRepository> { CarRepository(_carDao = get()) }
   single<ICarReadModel> {
      CarReadModel(
         _carDao = get(),
         _dispatcherIo = get(named("dispatcherIo")),
      )
   }
   single { CarValidator(_context = androidContext()) }

   single<ITDriveDao> { get<AppDatabase>().tDriveDao() }
   single<ITDriveRepository> { TDriveRepository(_tDriveDao = get()) }
   single<ITDriveReadModel> {
      TDriveReadModel(
         _tDriveDao = get(),
         _dispatcherIo = get(named("dispatcherIo")),
      )
   }
   single { TDriveValidator(_context = androidContext()) }
   // Der Use Case hat keinen Zustand. factory erzeugt ihn bei Bedarf.
   factory { TDriveUcSave(_repository = get()) }

   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get(),
         _carReadModel = get(),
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

   // Jeder Visit übergibt seine carId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      CarViewModel(
         carId = parameters.getOrNull<String>(),
         _repository = get(),
         _personReadModel = get(),
         _storage = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get<EffectDelegate<CarEffect>>(carEffectQualifier),
         _timing = get(),
      )
   }
   viewModel {
      CarsViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get<EffectDelegate<CarsEffect>>(carsEffectQualifier),
         _timing = get(),
      )
   }

   // Jeder Visit übergibt seine tDriveId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      TDriveViewModel(
         tDriveId = parameters.getOrNull<String>(),
         _repository = get(),
         _tDriveUcSave = get(),
         _personReadModel = get(),
         _carReadModel = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get<EffectDelegate<TDriveEffect>>(tDriveEffectQualifier),
         _timing = get(),
      )
   }
   viewModel {
      TDrivesViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get<EffectDelegate<TDrivesEffect>>(tDrivesEffectQualifier),
         _timing = get(),
      )
   }
}

/*
 * Didaktik
 * Dieses Modul verbindet die Klassen der App. Mit get fragt Koin nach dem
 * passenden Typ. Bildspeicher und Texte kommen aus den Modulen von Shared.
 *
 * Es gibt genau eine Datenbank. Alle drei DAOs stammen aus derselben
 * AppDatabase. Mit drei Datenbanken gäbe es keine Fremdschlüssel und keinen
 * JOIN.
 *
 * single erzeugt ein Objekt für die ganze App. viewModel bindet ein ViewModel
 * an seinen Besitzer. Die drei Listen behalten deshalb ihr ViewModel. Ein
 * Editor erhält bei jedem Visit ein neues.
 *
 * Lernziele
 * - Sie können mehrere DAOs aus einer Datenbank über Koin bereitstellen.
 * - Sie können single, factory und viewModel unterscheiden.
 */
