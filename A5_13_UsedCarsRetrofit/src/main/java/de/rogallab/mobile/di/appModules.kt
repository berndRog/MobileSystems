package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.readmodels.CarReadModel
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.data.readmodels.TDriveReadModel
import de.rogallab.mobile.data.remote.ICarWebservice
import de.rogallab.mobile.data.remote.IImageWebservice
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.ITDriveWebservice
import de.rogallab.mobile.data.remote.Seed
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.data.repositories.CarRepository
import de.rogallab.mobile.data.repositories.ImageRepository
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.data.repositories.TDriveRepository
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.domain.usecases.CarUcSave
import de.rogallab.mobile.domain.usecases.PersonUcSave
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
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit

fun appModule(): Module = module {
   single { AppTiming() }

   // Retrofit aus Shared erzeugt die Clients für alle Webservices.
   single<IPersonWebservice> { get<Retrofit>().create(IPersonWebservice::class.java) }
   single<ICarWebservice> { get<Retrofit>().create(ICarWebservice::class.java) }
   single<ITDriveWebservice> { get<Retrofit>().create(ITDriveWebservice::class.java) }
   single<IImageWebservice> { get<Retrofit>().create(IImageWebservice::class.java) }

   // ReadModels und Repositories halten keinen Bestand. Eine Instanz genügt.
   single<IImageRepository> {
      ImageRepository(_webservice = get(), _networkExceptionMapper = get())
   }
   single<IPersonRepository> {
      PersonRepository(_webservice = get(), _networkExceptionMapper = get())
   }
   single<IPersonReadModel> {
      PersonReadModel(_webservice = get(), _networkExceptionMapper = get())
   }
   single<ICarRepository> {
      CarRepository(_webservice = get(), _networkExceptionMapper = get())
   }
   single<ICarReadModel> {
      CarReadModel(_webservice = get(), _networkExceptionMapper = get())
   }
   single<ITDriveRepository> {
      TDriveRepository(
         _webservice = get(),
         _networkExceptionMapper = get(),
         _json = get(),
      )
   }
   single<ITDriveReadModel> {
      TDriveReadModel(_webservice = get(), _networkExceptionMapper = get())
   }

   // Use Cases sind zustandslos. Jeder Aufruf erhält eine neue Instanz.
   factory {
      PersonUcSave(
         _personRepository = get(),
         _imageRepository = get(),
         _imageFileStorage = get(),
      )
   }
   factory {
      CarUcSave(
         _carRepository = get(),
         _imageRepository = get(),
         _imageFileStorage = get(),
      )
   }

   single { Seed(_imageFileStorage = get()) }
   single {
      SeedApi(
         _personWeb = get(),
         _seed = get(),
         _personUcSave = get(),
         _carUcSave = get(),
         _tDriveRepository = get(),
      )
   }

   single { PersonValidator(context = androidContext()) }
   single { CarValidator(_context = androidContext()) }
   single { TDriveValidator(_context = androidContext()) }

   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get(),
         _personUcSave = get(),
         _carReadModel = get(),
         _storage = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
      )
   }
   viewModel {
      PeopleViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
      )
   }

   // Jeder Visit übergibt seine carId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      CarViewModel(
         carId = parameters.getOrNull<String>(),
         _repository = get(),
         _carUcSave = get(),
         _personReadModel = get(),
         _storage = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get<EffectDelegate<CarEffect>>(carEffectQualifier),
      )
   }
   viewModel {
      CarsViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get<EffectDelegate<CarsEffect>>(carsEffectQualifier),
      )
   }

   // Jeder Visit übergibt seine tDriveId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      TDriveViewModel(
         tDriveId = parameters.getOrNull<String>(),
         _repository = get(),
         _personReadModel = get(),
         _carReadModel = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get<EffectDelegate<TDriveEffect>>(tDriveEffectQualifier),
      )
   }
   viewModel {
      TDrivesViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get<EffectDelegate<TDrivesEffect>>(tDrivesEffectQualifier),
      )
   }
}

/*
 * Didaktik
 * Das Modul verbindet die Teile der App. Shared liefert Retrofit, OkHttp,
 * Json, den Bildspeicher und die Effects. Hier entstehen daraus Webservices,
 * Repositories, ReadModels, Use Cases und ViewModels.
 *
 * Gegenüber A5_02 ersetzen Webservices die DAOs. Die ViewModels bleiben
 * gleich aufgebaut. Sie erhalten nur andere Implementierungen derselben
 * Interfaces.
 *
 * Lernziele
 * - Sie können die Abhängigkeiten einer App in einem Koin-Modul ordnen.
 * - Sie können begründen, wann single und wann factory passt.
 */
