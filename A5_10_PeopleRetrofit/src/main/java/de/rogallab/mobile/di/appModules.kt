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
   single { AppTiming() }
   // Retrofit aus Shared erzeugt die Clients für beide Webservices.
   single<IPersonWebservice> { get<Retrofit>().create(IPersonWebservice::class.java) }
   single<IImageWebservice> { get<Retrofit>().create(IImageWebservice::class.java) }
   single<IPersonRepository> {
      PersonRepository(_webservice = get(), _networkExceptionMapper = get())
   }
   single<IImageRepository> {
      ImageRepository(_webservice = get(), _networkExceptionMapper = get())
   }
   single<IPersonReadModel> {
      PersonReadModel(_webservice = get(), _networkExceptionMapper = get())
   }
   factory {
      PersonUcSave(
         _personRepository = get(),
         _imageRepository = get(),
         _imageFileStorage = get(),
      )
   }
   single { Seed(_imageFileStorage = get()) }
   single { SeedApi(_personWeb = get(), _seed = get(), _personUcSave = get()) }
   single { PersonValidator(context = androidContext()) }
   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get(),
         _personUcSave = get(),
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
}
