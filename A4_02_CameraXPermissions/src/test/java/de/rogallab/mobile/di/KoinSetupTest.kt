package de.rogallab.mobile.di

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.Globals
import de.rogallab.mobile.shared.di.imageStorageModule
import de.rogallab.mobile.shared.di.utilitiesModule
import de.rogallab.mobile.ui.camerax.CameraViewModel
import de.rogallab.mobile.ui.videoviewer.VideoViewerViewModel
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before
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
   private val _viewModels = ViewModelStore()
   private lateinit var _koin: Koin

   @Before
   fun setUp() {
      val application = ApplicationProvider.getApplicationContext<Application>()
      _koin = startKoin {
         androidContext(application)
         // Keep this module list in sync with MainApplication.
         modules(appModule())
         modules(utilitiesModule())
         modules(imageStorageModule(Globals.imageDirectoryName))
      }.koin
   }

   @After
   fun tearDown() {
      _viewModels.clear()
      stopKoin()
   }

   @Test
   fun allViewModelsResolve() {
      _viewModels.put("camera", _koin.get<CameraViewModel>())
      _viewModels.put("videoViewer", _koin.get<VideoViewerViewModel> { parametersOf(null) })
   }

   @Test
   fun appEntryDefinitionsResolve() {
      assertNotNull(_koin.get<AppTiming>())
   }
}
