package de.rogallab.mobile.di

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.data.remote.*
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import retrofit2.Retrofit
import org.koin.core.parameter.parametersOf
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
import de.rogallab.mobile.domain.usecases.isLocalImagePath
import de.rogallab.mobile.domain.usecases.CarUcCreate
import de.rogallab.mobile.domain.usecases.CarUcDelete
import de.rogallab.mobile.domain.usecases.CarUcUpdate
import de.rogallab.mobile.domain.usecases.TDriveUcDelete
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageEdit
import de.rogallab.mobile.shared.domain.images.ImageSelectionMode
import de.rogallab.mobile.shared.ui.images.ImageEditDelegate
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.ui.cars.input_detail.CarEffect
import de.rogallab.mobile.ui.cars.input_detail.CarValidator
import de.rogallab.mobile.ui.cars.input_detail.CarViewModel
import de.rogallab.mobile.ui.cars.input_detail.MAX_CAR_IMAGE_COUNT
import de.rogallab.mobile.ui.cars.list.CarsEffect
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.people.create_detail.PersonValidator
import de.rogallab.mobile.ui.people.create_detail.PersonEffect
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

fun appModule(
   dispatcherIo: CoroutineContext = Dispatchers.IO
): Module = module {

   val tag = "<-appModule"

   Alog.i(tag, "single    -> CoroutineContext mit Dispatcher.IO")
   single { AppTiming() }

   Alog.i(tag, "single    -> CoroutineContext mit Dispatcher.IO")
   single<CoroutineContext>(named("dispatcherIo")) { dispatcherIo }
   single<CoroutineDispatcher>(named("dispatcherIo")) {
      // Reuse the injected context's dispatcher for Retrofit projections.
      requireNotNull(
         get<CoroutineContext>(named("dispatcherIo"))[ContinuationInterceptor] as? CoroutineDispatcher
      ) { "dispatcherIo must contain a CoroutineDispatcher" }
   }

   single<IImageWebservice> { get<Retrofit>().create(IImageWebservice::class.java) }
   single<IImageRepository> { ImageRepository(get(), get()) }
   factory { PersonUcSave(get(), get(), get()) }
   single<IPersonWebservice> { get<Retrofit>().create(IPersonWebservice::class.java) }
   single<ICarWebservice> { get<Retrofit>().create(ICarWebservice::class.java) }
   single<ITDriveWebservice> { get<Retrofit>().create(ITDriveWebservice::class.java) }

   single { Seed(_imageFileStorage = get<IImageFileStorage>()) }
   single { SeedApi(get(), get(), get(), get(), get(), get(), get()) }

   // Die Session des Auto-Editors schützt Server-URLs bei Dateioperationen.
   factory<IImageEdit> {
      val storage = get<IImageFileStorage>()
      de.rogallab.mobile.shared.ui.images.ImageEdit(
         object : IImageFileStorage by storage {
            override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> =
               if (imagePath != null && !imagePath.isLocalImagePath()) Result.success(Unit)
               else storage.deleteImageFromAppStorage(imagePath)
         }
      )
   }

   Alog.i(tag, "single    -> IPersonReadModel")
   single<IPersonReadModel> {
      PersonReadModel(webservice = get(), networkExceptionMapper = get())
   }
   Alog.i(tag, "single    -> IPersonRepository")
   single<PersonRepository> { PersonRepository(get(), get<NetworkExceptionMapper>()) }
   single<IPersonRepository> { get<PersonRepository>() }
   Alog.i(tag, "single    -> ICarReadModel")
   single<ICarReadModel> {
      CarReadModel(
         _repository = get<CarRepository>(),
         _people = get<PersonRepository>(),
         _dispatcherIo = get<CoroutineDispatcher>(named("dispatcherIo"))
      )
   }

   Alog.i(tag, "single    -> ICarRepository")
   single<CarRepository> { CarRepository(get(), get<NetworkExceptionMapper>()) }
   single<ICarRepository> { get<CarRepository>() }

   Alog.i(tag, "single    -> ITDriveReadModel")
   single<ITDriveReadModel> {
      TDriveReadModel(
         _repository = get<TDriveRepository>(),
         _people = get<PersonRepository>(),
         _cars = get<CarRepository>(),
         _dispatcherIo = get<CoroutineDispatcher>(named("dispatcherIo"))
      )
   }
   Alog.i(tag, "single    -> ITDriveRepository")
   single<TDriveRepository> { TDriveRepository(get(), get<NetworkExceptionMapper>()) }
   single<ITDriveRepository> { get<TDriveRepository>() }

   Alog.i(tag, "single    -> PersonValidator")
   single { PersonValidator(context = androidContext()) }
   Alog.i(tag, "single    -> CarValidator")
   single { CarValidator(context = androidContext()) }
   Alog.i(tag, "single    -> TDriveValidator")
   single { TDriveValidator(context = androidContext()) }

   factory { parameters -> CarUcCreate(get(), parameters.get<IImageEdit>(), get(), get()) }
   factory { parameters -> CarUcUpdate(get(), parameters.get<IImageEdit>(), get(), get()) }

   factory { CarUcDelete(get()) }
   Alog.i(tag, "factory   -> TDriveUcDelete")
   factory { TDriveUcDelete(_repository = get()) }


   viewModel { parameters ->
      PersonViewModel(
         personId = parameters.getOrNull<String>(),
         repository = get(),
         carReadModel = get(),
         storage = get(),
         strings = get(),
         validator = get(),
         effectDelegate = get(personEffectQualifier),
         savePerson = get(),
      )
   }

   viewModel {
      PeopleViewModel(
         readModel = get(),
         repository = get(),
         strings = get(),
         effectDelegate = get(peopleEffectQualifier),
      )
   }

   viewModel { parameters ->
      // IImageEdit is a factory: fetch it once so that the ViewModel and both
      // save use cases share the same image edit session.
      val imageEdit = get<IImageEdit>()

      CarViewModel(
         carId = parameters.getOrNull<String>(),
         _carRepository = get<ICarRepository>(),
         _personReadModel = get<IPersonReadModel>(),
         _stringProvider = get(),
         _validator = get<CarValidator>(),
         _images = ImageEditDelegate(
            session = imageEdit, storage = get<IImageFileStorage>(),
            mode = ImageSelectionMode.APPEND, maxImages = MAX_CAR_IMAGE_COUNT,
         ),
         _carUcCreate = get<CarUcCreate> { parametersOf(imageEdit) },
         _carUcUpdate = get<CarUcUpdate> { parametersOf(imageEdit) },
         _timing = get<AppTiming>(),
         _effectDelegate =
            get<EffectDelegate<CarEffect>>(carEffectQualifier),
      )
   }
   viewModel {
      CarsViewModel(
         _readModel = get<ICarReadModel>(),
         _carUcDelete = get<CarUcDelete>(),
         _stringProvider = get<IStringProvider>(),
         _timing = get<AppTiming>(),
         _effectDelegate = get<EffectDelegate<CarsEffect>>(carsEffectQualifier),
      )
   }

   viewModel { parameters ->
      TDriveViewModel(
         tDriveId = parameters.getOrNull<String>(),
         _tDriveRepository = get<ITDriveRepository>(),
         _personReadModel = get<IPersonReadModel>(),
         _carReadModel = get<ICarReadModel>(),
         _stringProvider = get<IStringProvider>(),
         _validator = get<TDriveValidator>(),
         _timing = get<AppTiming>(),
         _effectDelegate = get<EffectDelegate<TDriveEffect>>(tDriveEffectQualifier),
      )
   }

   viewModel {
      TDrivesViewModel(
         _readModel = get< ITDriveReadModel>(),
         _tDriveUcDelete = get<TDriveUcDelete>(),
         _stringProvider = get<IStringProvider>(),
         _timing = get<AppTiming>(),
         _effectDelegate =
            get<EffectDelegate<TDrivesEffect>>(tDrivesEffectQualifier),
      )
   }

}

/*
 * Didaktik und Lernziele
 *
 * - Netzwerk-Infrastruktur kommt unverändert aus Shared; hier werden die drei
 *   fachlichen Webservices, Repository-Singletons und ReadModels verbunden.
 * - Das ReadModel für Personen lädt Listen direkt vom Webservice.
 * - Der Auto-Editor erhält eine URL-geschützte IImageEdit-Session.
 * - Der Delegate und die Save-Use-Cases des Auto-Editors teilen die Session.
 *   Der Person-Editor verwendet den Dateispeicher direkt.
 * - Personen ersetzen ein Bild, Fahrzeuge ergänzen Bilder bis zum vorhandenen Limit.
 * - ReadModels verwenden den injizierten Dispatcher; UI und Domain kennen keine DAOs.
 */
