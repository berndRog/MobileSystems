package de.rogallab.mobile.di

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.BuildConfig
import de.rogallab.mobile.Globals
import de.rogallab.mobile.data.remote.SeedApi
import de.rogallab.mobile.shared.di.imageStorageModule
import de.rogallab.mobile.shared.di.networkModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.cars.create_update.CarViewModel
import de.rogallab.mobile.ui.cars.list.CarsViewModel
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import de.rogallab.mobile.ui.tdrives.create_update.TDriveViewModel
import de.rogallab.mobile.ui.tdrives.list.TDrivesViewModel
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class KoinSetupTest {
   // Keep ViewModel jobs queued so resolution does not read data.
   @get:Rule val mainDispatcherRule = MainDispatcherRule()
   private val _viewModels = ViewModelStore()
   private lateinit var _koin: Koin

   @Before
   fun setUp() {
      val application = ApplicationProvider.getApplicationContext<Application>()
      _koin = startKoin {
         androidContext(application)
         // Keep this module list in sync with MainApplication.
         modules(
            networkModule(
               baseUrl = Globals.baseUrl,
               isDebug = BuildConfig.DEBUG,
            ),
         )
         modules(effectModule())
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
         modules(appModule())
      }.koin
   }

   @After
   fun tearDown() {
      _viewModels.clear()
      stopKoin()
   }

   @Test
   fun allViewModelsResolve() {
      _viewModels.put("person", _koin.get<PersonViewModel> { parametersOf(null) })
      _viewModels.put("people", _koin.get<PeopleViewModel>())
      _viewModels.put("car", _koin.get<CarViewModel> { parametersOf(null) })
      _viewModels.put("cars", _koin.get<CarsViewModel>())
      _viewModels.put("tDrive", _koin.get<TDriveViewModel> { parametersOf(null) })
      _viewModels.put("tDrives", _koin.get<TDrivesViewModel>())
   }

   @Test
   fun appEntryDefinitionsResolve() {
      assertNotNull(_koin.get<AppTiming>())
      assertNotNull(_koin.get<IStringProvider>())
      assertNotNull(_koin.get<SeedApi>())
   }
}
