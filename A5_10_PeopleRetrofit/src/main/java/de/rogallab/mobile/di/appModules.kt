package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.data.remote.IImageWebservice
import de.rogallab.mobile.data.remote.IPersonWebservice
import de.rogallab.mobile.data.remote.Seed
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.data.repositories.ImageRepository
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.readmodels.IPersonReadModel
import de.rogallab.mobile.domain.repositories.IImageRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcSave
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_update.PersonEffect
import de.rogallab.mobile.ui.people.create_update.PersonValidator
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit

fun appModule(): Module = module {
   single<AppTiming> { AppTiming() }
   // Retrofit aus Shared erzeugt die Clients für beide Webservices.
   single<IPersonWebservice> { get<Retrofit>().create(IPersonWebservice::class.java) }
   single<IImageWebservice> { get<Retrofit>().create(IImageWebservice::class.java) }
   single<IPersonRepository> {
      PersonRepository(
         _webservice = get<IPersonWebservice>(),
         _networkExceptionMapper = get<NetworkExceptionMapper>(),
      )
   }
   single<IImageRepository> {
      ImageRepository(
         _webservice = get<IImageWebservice>(),
         _networkExceptionMapper = get<NetworkExceptionMapper>(),
      )
   }
   single<IPersonReadModel> {
      PersonReadModel(
         _webservice = get<IPersonWebservice>(),
         _networkExceptionMapper = get<NetworkExceptionMapper>(),
      )
   }
   factory<PersonUcSave> {
      PersonUcSave(
         _personRepository = get<IPersonRepository>(),
         _imageRepository = get<IImageRepository>(),
         _imageFileStorage = get<IImageFileStorage>(),
      )
   }
   single<Seed> { Seed(_imageFileStorage = get<IImageFileStorage>()) }
   single<SeedApi> {
      SeedApi(
         _personWeb = get<IPersonWebservice>(),
         _seed = get<Seed>(),
         _personUcSave = get<PersonUcSave>(),
      )
   }
   single<PersonValidator> { PersonValidator(context = androidContext()) }
   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get<IPersonRepository>(),
         _personUcSave = get<PersonUcSave>(),
         _storage = get<IImageFileStorage>(),
         _strings = get<IStringProvider>(),
         _validator = get<PersonValidator>(),
         effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
      )
   }
   viewModel {
      PeopleViewModel(
         _readModel = get<IPersonReadModel>(),
         _repository = get<IPersonRepository>(),
         _strings = get<IStringProvider>(),
         effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
      )
   }
}
