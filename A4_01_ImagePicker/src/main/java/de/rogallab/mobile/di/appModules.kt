package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.local.Seed
import de.rogallab.mobile.data.local.SeedDatabase
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.shared.data.local.IPersonDao
import de.rogallab.mobile.shared.data.local.database.AppDatabasePerson
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.koin.core.qualifier.named
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel

fun appModule(dispatcherIo: CoroutineDispatcher = Dispatchers.IO): Module = module {
   val tag = "<-appModule"

   Alog.i(tag, "single    -> AppTiming")
   single { AppTiming() }
   single<CoroutineDispatcher>(named("dispatcherIo")) { dispatcherIo }

   Alog.i(tag, "single    -> Seed")
   single<Seed> {
      Seed(
         _imageFileStorage = get<IImageFileStorage>(),
      )
   }
   Alog.i(tag, "single    -> SeedDatabase")
   single<SeedDatabase> {
      SeedDatabase(
         _personDao = get<IPersonDao>(),
         _database = get<AppDatabasePerson>(),
         _seed = get<Seed>(),
      )
   }

   // ReadModel und Repository stellen Beobachtung und Schreiboperationen
   // über getrennte Verträge bereit.
   Alog.i(tag, "single    -> PersonReadModel: IPersonReadModel")
   single<IPersonReadModel> {
      PersonReadModel(
         _personDao = get<IPersonDao>(),
         _dispatcherIo = get(named("dispatcherIo")),
      )
   }

   Alog.i(tag, "single    -> PersonRepository: IPersonRepository")
   single<IPersonRepository> {
      PersonRepository(
         _personDao = get<IPersonDao>(),
      )
   }

   Alog.i(tag, "single    -> PersonValidator")
   single<PersonValidator> {
      PersonValidator(
         context = androidContext(),
      )
   }

   // Jeder Visit übergibt seine personId und erhält ein eigenes ViewModel.
   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         repository = get(),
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
}
