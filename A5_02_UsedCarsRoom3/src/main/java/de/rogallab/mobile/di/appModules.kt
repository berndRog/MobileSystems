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
import de.rogallab.mobile.data.local.database.SeedDatabase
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
import de.rogallab.mobile.ui.cars.input_detail.CarEffect
import de.rogallab.mobile.ui.cars.input_detail.CarValidator
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.tdrives.input_detail.TDriveEffect
import de.rogallab.mobile.ui.tdrives.input_detail.TDriveValidator
import de.rogallab.mobile.ui.tdrives.input_detail.TDriveViewModel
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
      requireNotNull(get<CoroutineContext>(named("dispatcherIo"))[ContinuationInterceptor]
         as? CoroutineDispatcher)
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
   single<ICarRepository> { CarRepository(_dao = get()) }
   single<ICarReadModel> {
      CarReadModel(
         _carDao = get(),
         _dispatcherIo = get(named("dispatcherIo")),
      )
   }
   single { CarValidator(context = androidContext()) }

   single<ITDriveDao> { get<AppDatabase>().tDriveDao() }
   single<ITDriveRepository> { TDriveRepository(_dao = get()) }
   single<ITDriveReadModel> {
      TDriveReadModel(
         _tDriveDao = get(),
         _dispatcherIo = get(named("dispatcherIo")),
      )
   }
   single { TDriveValidator(context = androidContext()) }
   factory { TDriveUcSave(_repository = get()) }

   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         repository = get(),
         carReadModel = get(),
         storage = get(),
         strings = get(),
         validator = get(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
         timing = get(),
      )
   }
   viewModel {
      PeopleViewModel(
         readModel = get(),
         repository = get(),
         strings = get(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
         timing = get(),
      )
   }

   // Jeder Visit übergibt seine carId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      CarViewModel(
         carId = parameters.getOrNull<String>(),
         repository = get(),
         personReadModel = get(),
         storage = get(),
         strings = get(),
         validator = get(),
         effectDelegate = get<EffectDelegate<CarEffect>>(carEffectQualifier),
         timing = get(),
      )
   }
   viewModel {
      CarsViewModel(
         readModel = get(),
         repository = get(),
         strings = get(),
         effectDelegate = get<EffectDelegate<CarsEffect>>(carsEffectQualifier),
         timing = get(),
      )
   }

   // Jeder Visit übergibt seine tDriveId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      TDriveViewModel(
         tDriveId = parameters.getOrNull<String>(),
         repository = get(),
         tDriveUcSave = get(),
         personReadModel = get(),
         carReadModel = get(),
         strings = get(),
         validator = get(),
         effectDelegate = get<EffectDelegate<TDriveEffect>>(tDriveEffectQualifier),
         timing = get(),
      )
   }
   viewModel {
      TDrivesViewModel(
         readModel = get(),
         repository = get(),
         strings = get(),
         effectDelegate = get<EffectDelegate<TDrivesEffect>>(tDrivesEffectQualifier),
         timing = get(),
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * - AppDatabase, die drei DAOs und die drei Repository-Implementierungen
 *   gehören vollständig zum A5_02-Modul. Shared liefert
 *   allgemeine Infrastruktur.
 *
 * - Dazu zählt ausdrücklich auch IImageFileStorage. Personen und Fahrzeuge
 *   verwenden denselben Shared-Dienst; A5_02 implementiert keine eigene
 *   Datei- oder ImagePicker-Infrastruktur.
 *
 * - SeedDatabase läuft als Room-Erstellungs-Callback. Seed erhält den
 *   IImageFileStorage per Dependency Injection.
 *
 * - Jeder Feature-Bereich besitzt einen eigenen EffectDelegate. Ein globales
 *   CoordinatorViewModel ist weder für Navigation noch für Meldungen notwendig.
 *
 * Lernziele:
 *
 * - Zustandsbehaftete Abhängigkeiten im Composition Root bewusst teilen.
 * - Relationale Room-Regeln und Dateiverwaltung gemeinsam berücksichtigen.
 */
