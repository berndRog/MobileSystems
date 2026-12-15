package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.local.Seed
import de.rogallab.mobile.data.local.SeedDatabase
import de.rogallab.mobile.data.repositories.PersonRepository
import de.rogallab.mobile.domain.repositories.IPersonRepository
import de.rogallab.mobile.domain.usecases.PersonUcCreate
import de.rogallab.mobile.domain.usecases.PersonUcDelete
import de.rogallab.mobile.domain.usecases.PersonUcUpdate
import de.rogallab.mobile.shared.data.local.IPersonDao
import de.rogallab.mobile.shared.data.local.database.AppDatabasePerson
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.shared.ui.images.ImageEditDelegate
import de.rogallab.mobile.shared.domain.images.ImageSelectionMode
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
import de.rogallab.mobile.ui.people.create_detail.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleEffect
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.core.qualifier.named
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import de.rogallab.mobile.data.readmodels.PersonReadModel
import de.rogallab.mobile.domain.readmodels.IPersonReadModel

/** Stellt die App-Bindings auf Basis der Shared-Room-Infrastruktur bereit. */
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

   // Die Factories erhalten die konkrete Editor-Session als Parameter.
   Alog.i(tag, "factory   -> PersonUcCreate")
   factory<PersonUcCreate> { parameters ->
      PersonUcCreate(
         _repository = get<IPersonRepository>(),
         _imageEdit = parameters.get<IImageEdit>(),
      )
   }

   Alog.i(tag, "factory   -> PersonUcUpdate")
   factory<PersonUcUpdate> { parameters ->
      PersonUcUpdate(
         _repository = get<IPersonRepository>(),
         _imageEdit = parameters.get<IImageEdit>(),
      )
   }

   Alog.i(tag, "viewModel -> PersonViewModel")
   viewModel { parameters ->
      // Eine Editor-Session wird einmal für diesen Visit aufgelöst.
      // Das Delegate und die beiden Use Cases zum Speichern
      // verwenden dieselbe Instanz.
      val imageEdit = get<IImageEdit>()

      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         _repository = get<IPersonRepository>(),
         _stringProvider = get<IStringProvider>(),
         _validator = get<PersonValidator>(),
         _images = ImageEditDelegate(
            session = imageEdit,
            storage = get<IImageFileStorage>(),
            mode = ImageSelectionMode.REPLACE,
            maxImages = 1,
         ),
         _personUcCreate = get<PersonUcCreate> {
            parametersOf(imageEdit)
         },
         _personUcUpdate = get<PersonUcUpdate> {
            parametersOf(imageEdit)
         },
         _timing = get<AppTiming>(),
         _effectDelegate = get<EffectDelegate<PersonEffect>>(personEffectQualifier),
      )
   }

   Alog.i(tag, "factory   -> PersonUcDelete")
   factory<PersonUcDelete> {
      PersonUcDelete(
         _repository = get<IPersonRepository>(),
         _imageFileStorage = get<IImageFileStorage>(),
      )
   }

   // Das Listen-ViewModel beobachtet das ReadModel und delegiert bestätigte
   // Löschungen an den Use Case.
   Alog.i(tag, "viewModel -> PeopleViewModel")
   viewModel {
      PeopleViewModel(
         _readModel = get<IPersonReadModel>(),
         _personUcDelete = get<PersonUcDelete>(),
         _stringProvider = get<IStringProvider>(),
         _timing = get<AppTiming>(),
         _effectDelegate = get<EffectDelegate<PeopleEffect>>(peopleEffectQualifier),
      )
   }
}

/*
 * Didaktik und Lernziele
 *
 * Repository und ReadModel lösen denselben Shared-DAO auf. Das ReadModel
 * liefert die Listenprojektion, während das Repository Einzelabruf und
 * Schreiboperationen anbietet.
 *
 * Koin erzeugt eine Bild-Editor-Session pro PersonViewModel. Delegate und
 * Save-Use-Cases teilen diese Instanz. Der Delete-Use-Case greift auf den
 * Dateispeicher zu, weil er die Bilddatei der geladenen Person bereinigt.
 */
