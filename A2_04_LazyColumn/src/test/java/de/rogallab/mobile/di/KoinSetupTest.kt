package de.rogallab.mobile.di

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.Globals
import de.rogallab.mobile.peopledata.data.local.SeedDatabase
import de.rogallab.mobile.peopledata.di.databaseModulePerson
import de.rogallab.mobile.ui.people.create_update.PersonViewModel
import de.rogallab.mobile.ui.people.list.PeopleViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@OptIn(ExperimentalCoroutinesApi::class)
class KoinSetupTest {
   private val _viewModels = ViewModelStore()
   private lateinit var _koin: Koin

   @Before
   fun setUp() {
      // Queue observation until teardown cancels it.
      Dispatchers.setMain(StandardTestDispatcher())
      val application = ApplicationProvider.getApplicationContext<Application>()
      _koin = startKoin {
         androidContext(application)
         // Keep this module list in sync with MainApplication.
         modules(appModule())
         modules(databaseModulePerson(Globals.databaseName))
      }.koin
   }

   @After
   fun tearDown() {
      _viewModels.clear()
      stopKoin()
      Dispatchers.resetMain()
   }

   @Test
   fun allViewModelsResolve() {
      _viewModels.put("person", _koin.get<PersonViewModel>())
      _viewModels.put("people", _koin.get<PeopleViewModel>())
   }

   @Test
   fun appEntryDefinitionsResolve() {
      assertNotNull(_koin.get<SeedDatabase>())
   }
}
