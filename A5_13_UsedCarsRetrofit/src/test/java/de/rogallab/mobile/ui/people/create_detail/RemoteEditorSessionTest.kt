package de.rogallab.mobile.ui.people.create_detail

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.di.appModule
import de.rogallab.mobile.di.effectModule
import de.rogallab.mobile.data.remote.*
import de.rogallab.mobile.data.repositories.*
import de.rogallab.mobile.domain.repositories.*
import de.rogallab.mobile.domain.readmodels.*
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.testing.*
import de.rogallab.mobile.ui.cars.input_detail.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RemoteEditorSessionTest {
   @get:Rule val dispatcher = MainDispatcherRule()
   @get:Rule val folder = TemporaryFolder()
   private val storage = FakeImageFileStorage()
   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val application get() = koinApplication {
      androidContext(context)
      modules(appModule(dispatcher.testDispatcher), effectModule(), module {
         single<IPersonWebservice> { FakePersonWebservice().apply {
            people += FakePersonWebservice.personDto()
         } }
         single<ICarWebservice> { FakeCarWebservice() }
         single<ITDriveWebservice> { FakeTDriveWebservice() }
         single { NetworkExceptionMapper() }
         single { AppTiming(delayRead = 0, delayWrite = 0) }
         single<IStringProvider> { FakeStringProvider() }
         single<IImageFileStorage> { storage }
      })
   }

   @Test fun productionBindings_shareRepositoryInstancesWithPortsAndReadModels() =
      runTest(dispatcher.testDispatcher) {
         val app = application
         try {
            assertSame(app.koin.get<PersonRepository>(), app.koin.get<IPersonRepository>())
            assertSame(app.koin.get<CarRepository>(), app.koin.get<ICarRepository>())
            assertSame(app.koin.get<TDriveRepository>(), app.koin.get<ITDriveRepository>())
            assertEquals(1, app.koin.get<IPersonReadModel>().observeListItems().first().getOrThrow().size)
            assertEquals(1, app.koin.get<ICarReadModel>().observeListItems().first().getOrThrow().size)
            assertTrue(app.koin.get<ITDriveReadModel>().observeListItems().first().getOrThrow().isEmpty())
         } finally { app.close() }
      }

   @Test fun personEditors_haveIsolatedSessions_andCleanupOnlyTheirOwnSuccessfulUpload() =
      runTest(dispatcher.testDispatcher) {
         val app = application
         val store = ViewModelStore()
         val firstPath = folder.newFile("first.jpg").absolutePath
         val secondPath = folder.newFile("second.jpg").absolutePath
         try {
            val first = app.koin.get<PersonViewModel>().also { store.put("first", it) }
            val second = app.koin.get<PersonViewModel>().also { store.put("second", it) }
            first.onIntent(PersonIntent.CameraImageTaken(firstPath))
            second.onIntent(PersonIntent.CameraImageTaken(secondPath))
            first.onIntent(PersonIntent.FirstNameChange("Ada"))
            first.onIntent(PersonIntent.LastNameChange("Lovelace"))
            first.onIntent(PersonIntent.Save)
            advanceUntilIdle()
            assertEquals(firstPath, first.stateFlow.value.form.imagePath)
            assertEquals(secondPath, second.stateFlow.value.form.imagePath)
            assertTrue(firstPath in storage.deletedPaths)
            assertFalse(secondPath in storage.deletedPaths)
            second.onIntent(PersonIntent.Cancel)
            advanceUntilIdle()
            assertTrue(secondPath in storage.deletedPaths)
            assertTrue(storage.deletedPaths.filterNotNull().none { it.startsWith("http", true) })
         } finally { store.clear(); app.close() }
      }

   @Test fun carEditors_shareSessionWithSave_andNeverDeleteServerUrlsLocally() =
      runTest(dispatcher.testDispatcher) {
         val app = application
         val store = ViewModelStore()
         val firstPath = folder.newFile("car-first.jpg").absolutePath
         val secondPath = folder.newFile("car-second.jpg").absolutePath
         try {
            val first = app.koin.get<CarViewModel> {
               org.koin.core.parameter.parametersOf("c1")
            }.also { store.put("first", it) }
            val second = app.koin.get<CarViewModel> {
               org.koin.core.parameter.parametersOf("c1")
            }.also { store.put("second", it) }
            advanceUntilIdle()
            first.onIntent(CarIntent.GalleryImagesSelected(emptyList()))
            first.onIntent(CarIntent.CameraImageTaken(firstPath))
            second.onIntent(CarIntent.CameraImageTaken(secondPath))
            first.onIntent(CarIntent.ImageRemoved(FakeCarWebservice.IMAGE_URL))
            first.onIntent(CarIntent.Save)
            advanceUntilIdle()
            assertTrue(firstPath in storage.deletedPaths)
            assertFalse(secondPath in storage.deletedPaths)
            assertTrue(storage.deletedPaths.filterNotNull().none { it.startsWith("http", true) })
            assertEquals(listOf(firstPath), first.stateFlow.value.form.imagePaths)
            second.onIntent(CarIntent.Cancel)
            advanceUntilIdle()
            assertTrue(secondPath in storage.deletedPaths)
            assertTrue(storage.deletedPaths.filterNotNull().none { it.startsWith("http", true) })
         } finally { store.clear(); app.close() }
      }
}

/*
 * Didaktik und Lernziele
 *
 * - Die echte App-Koin-Konfiguration wird mit kontrollierten Webservices geprüft.
 * - Repositories bleiben Singleton, Bildsessions bleiben pro Editor isoliert.
 * - Delegate, Save-Use-Cases und URL-Schutz arbeiten gemeinsam ohne Serverzugriff.
 */
