package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.remote.*
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import retrofit2.Retrofit
import de.rogallab.mobile.data.readmodels.CarReadModel
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.data.readmodels.TDriveReadModel
import de.rogallab.mobile.data.repositories.CarRepository
import de.rogallab.mobile.data.repositories.ImageRepository
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.data.repositories.TDriveRepository
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.domain.usecases.CarUcSave
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.cars.create_update.CarEffect
import de.rogallab.mobile.ui.cars.create_update.CarValidator
import de.rogallab.mobile.ui.cars.create_update.CarViewModel
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.PersonEffect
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

fun appModule(): Module = module {

   single { AppTiming() }

   // Retrofit aus Shared erzeugt die Clients für alle Webservices.
   single<IImageWebservice> { get<Retrofit>().create(IImageWebservice::class.java) }
   single<IImageRepository> { ImageRepository(get(), get()) }
   // Use Cases sind zustandslos. Jeder Aufruf erhält eine neue Instanz.
   factory { PersonUcSave(get(), get(), get()) }
   single<IPersonWebservice> { get<Retrofit>().create(IPersonWebservice::class.java) }
   single<ICarWebservice> { get<Retrofit>().create(ICarWebservice::class.java) }
   single<ITDriveWebservice> { get<Retrofit>().create(ITDriveWebservice::class.java) }

   single { Seed(_imageFileStorage = get<IImageFileStorage>()) }
   single { SeedApi(get(), get(), get(), get(), get()) }

   factory { CarUcSave(get(), get(), get()) }

   // ReadModels und Repositories halten keinen Bestand. Eine Instanz genügt.
   single<IPersonReadModel> { PersonReadModel(get(), get()) }
   single<ICarReadModel> { CarReadModel(get(), get()) }
   single<ITDriveReadModel> { TDriveReadModel(get(), get()) }

   single<IPersonRepository> { PersonRepository(get(), get<NetworkExceptionMapper>()) }
   single<ICarRepository> { CarRepository(get(), get<NetworkExceptionMapper>()) }
   single<ITDriveRepository> { TDriveRepository(get(), get<NetworkExceptionMapper>(), get()) }

   single { PersonValidator(context = androidContext()) }
   single { CarValidator(_context = androidContext()) }
   single { TDriveValidator(_context = androidContext()) }




   // Jeder Visit eines Editors übergibt seine id und erhält ein eigenes
   // ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get(),
         _carReadModel = get(),
         _storage = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get(personEffectQualifier),
         _savePerson = get(),
      )
   }

   viewModel {
      PeopleViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get(peopleEffectQualifier),
      )
   }

   viewModel { parameters ->
      CarViewModel(
         carId = parameters.getOrNull<String>(),
         _repository = get(),
         _personReadModel = get(),
         _storage = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get(carEffectQualifier),
         _saveCar = get(),
      )
   }

   viewModel {
      CarsViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get(carsEffectQualifier),
      )
   }

   viewModel { parameters ->
      TDriveViewModel(
         tDriveId = parameters.getOrNull<String>(),
         _repository = get(),
         _personReadModel = get(),
         _carReadModel = get(),
         _strings = get(),
         _validator = get(),
         effectDelegate = get(tDriveEffectQualifier),
      )
   }

   viewModel {
      TDrivesViewModel(
         _readModel = get(),
         _repository = get(),
         _strings = get(),
         effectDelegate = get(tDrivesEffectQualifier),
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
