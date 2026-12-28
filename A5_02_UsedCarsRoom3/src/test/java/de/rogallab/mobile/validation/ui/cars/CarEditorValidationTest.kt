package de.rogallab.mobile.validation.ui.cars

import android.app.Application
import android.net.Uri
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.testing.CarEditorFixture
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.cars.create_update.CarEditorMode
import de.rogallab.mobile.ui.cars.create_update.CarEffect
import de.rogallab.mobile.ui.cars.create_update.CarIntent
import de.rogallab.mobile.ui.cars.create_update.CarLoadFailure
import de.rogallab.mobile.ui.cars.create_update.CarViewModel
import de.rogallab.mobile.ui.cars.create_update.MAX_CAR_IMAGE_COUNT
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CarEditorValidationTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = CarEditorFixture()
   private val _golf = Car(manufacturer = "VW", model = "Golf", price = 12000,
      imagePaths = listOf("/images/golf.jpg"), id = "c1", personId = "p1")

   @After fun close() = _fixture.close()

   @Test fun failedLoadOffersRetryAndRetryLoadsTheCar() = runTest(main.testDispatcher) {
      _fixture.repository.find = { Result.failure(IllegalStateException("offline")) }
      val editor = _fixture.open(id = _golf.id)
      runCurrent()
      val mode = editor.stateFlow.value.mode as CarEditorMode.LoadFailed
      assertTrue(mode.failure is CarLoadFailure.Failed)
      // Input is blocked while the car is missing.
      editor.onIntent(CarIntent.ManufacturerChanged("Audi"))
      assertEquals("", editor.stateFlow.value.form.manufacturer)

      _fixture.repository.find = { Result.success(_golf) }
      editor.onIntent(CarIntent.RetryLoad)
      runCurrent()
      assertEquals(CarEditorMode.Ready, editor.stateFlow.value.mode)
      assertEquals("VW", editor.stateFlow.value.form.manufacturer)
   }

   @Test fun missingCarOffersNoRetry() = runTest(main.testDispatcher) {
      var calls = 0
      _fixture.repository.find = { calls++; Result.success(null) }
      val editor = _fixture.open(id = "missing")
      runCurrent()
      val mode = editor.stateFlow.value.mode as CarEditorMode.LoadFailed
      assertTrue(mode.failure is CarLoadFailure.NotFound)

      editor.onIntent(CarIntent.RetryLoad)
      runCurrent()
      assertEquals(1, calls)
      editor.effects.test {
         editor.onIntent(CarIntent.Cancel)
         assertEquals(CarEffect.Cancelled, awaitItem())
      }
   }

   @Test fun repeatedSaveWritesOnceAndCancelWaitsForTheWrite() = runTest(main.testDispatcher) {
      val release = CompletableDeferred<Unit>()
      var calls = 0
      val repository = object : ICarRepository by _fixture.repository {
         override suspend fun create(car: Car): Result<Unit> {
            calls++
            release.await()
            return _fixture.repository.create(car)
         }
      }
      val editor = _fixture.open(repository = repository).withValidInput()

      editor.effects.test {
         editor.onIntent(CarIntent.Save)
         assertEquals(CarEditorMode.Saving, editor.stateFlow.value.mode)
         editor.onIntent(CarIntent.Save)
         editor.onIntent(CarIntent.Cancel)
         editor.onIntent(CarIntent.ModelChanged("Polo"))
         runCurrent()
         assertEquals(1, calls)
         expectNoEvents()

         release.complete(Unit)
         assertEquals(CarEffect.Saved("VW Golf"), awaitItem())
         assertEquals("Golf", _fixture.repository.created.single().model)
         editor.onIntent(CarIntent.Save)
         runCurrent()
         assertEquals(1, calls)
         expectNoEvents()
      }
   }

   @Test fun failedSaveKeepsTheInput() = runTest(main.testDispatcher) {
      _fixture.repository.createResult = Result.failure(IllegalStateException("write failed"))
      val editor = _fixture.open().withValidInput()
      val form = editor.stateFlow.value.form

      editor.effects.test {
         editor.onIntent(CarIntent.Save)
         assertTrue(awaitItem() is CarEffect.ShowError)
         assertEquals(CarEditorMode.Ready, editor.stateFlow.value.mode)
         assertEquals(form, editor.stateFlow.value.form)
         expectNoEvents()
      }
   }

   @Test fun cancellationDuringLoadIsNoErrorMessage() = runTest(main.testDispatcher) {
      _fixture.repository.find = { throw CancellationException("load cancelled") }
      val editor = _fixture.open(id = _golf.id)

      editor.effects.test {
         runCurrent()
         assertEquals(CarEditorMode.Loading, editor.stateFlow.value.mode)
         expectNoEvents()
      }
   }

   @Test fun failedPeopleObservationOffersRetry() = runTest(main.testDispatcher) {
      _fixture.people.failingObservations = 1
      val editor = _fixture.open()
      runCurrent()
      assertNotNull(editor.stateFlow.value.peopleLoadFailure)
      assertFalse(editor.stateFlow.value.isPeopleLoading)
      // The editor itself stays usable.
      assertEquals(CarEditorMode.Ready, editor.stateFlow.value.mode)

      editor.onIntent(CarIntent.RetryPeople)
      runCurrent()
      assertNull(editor.stateFlow.value.peopleLoadFailure)
      assertEquals("p1", editor.stateFlow.value.people.single().id)
      assertEquals(2, _fixture.people.observations)

      editor.onIntent(CarIntent.RetryPeople)
      runCurrent()
      assertEquals(2, _fixture.people.observations)
   }

   @Test fun oneFailedImageKeepsTheOthersAndShowsOneMessage() = runTest(main.testDispatcher) {
      val storage = object : IImageFileStorage by _fixture.storage {
         override suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String> =
            if (sourceUri.lastPathSegment == "2") Result.failure(IllegalStateException("broken"))
            else Result.success("/images/${sourceUri.lastPathSegment}.jpg")
      }
      val editor = _fixture.open(storage = storage)
      val uris = (1..3).map { Uri.parse("content://g/$it") }

      editor.effects.test {
         editor.onIntent(CarIntent.GalleryImagesSelected(uris))
         assertTrue(awaitItem() is CarEffect.ShowError)
         assertEquals(listOf("/images/1.jpg", "/images/3.jpg"), editor.stateFlow.value.form.imagePaths)
         assertEquals(CarEditorMode.Ready, editor.stateFlow.value.mode)
         expectNoEvents()
      }
   }

   @Test fun imagesAreLimitedToEight() = runTest(main.testDispatcher) {
      var copies = 0
      val storage = object : IImageFileStorage by _fixture.storage {
         override suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String> =
            Result.success("/images/${++copies}.jpg")
      }
      val editor = _fixture.open(storage = storage)
      val uris = (1..10).map { Uri.parse("content://g/$it") }

      editor.onIntent(CarIntent.GalleryImagesSelected(uris))
      runCurrent()
      assertEquals(MAX_CAR_IMAGE_COUNT, editor.stateFlow.value.form.imagePaths.size)
      // Only the free places are copied.
      assertEquals(MAX_CAR_IMAGE_COUNT, copies)

      editor.onIntent(CarIntent.CameraImageTaken("/images/camera.jpg"))
      assertEquals(MAX_CAR_IMAGE_COUNT, editor.stateFlow.value.form.imagePaths.size)
      assertFalse("/images/camera.jpg" in editor.stateFlow.value.form.imagePaths)
   }

   @Test fun textInputIsAllowedDuringImportButSaveIsBlocked() = runTest(main.testDispatcher) {
      val release = CompletableDeferred<Result<String>>()
      val storage = object : IImageFileStorage by _fixture.storage {
         override suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String> =
            release.await()
      }
      val editor = _fixture.open(storage = storage).withValidInput()
      editor.onIntent(CarIntent.GalleryImagesSelected(listOf(Uri.parse("content://g/1"))))
      assertEquals(CarEditorMode.ImportingImage, editor.stateFlow.value.mode)

      editor.onIntent(CarIntent.ModelChanged("Polo"))
      editor.onIntent(CarIntent.SellerChanged("p2"))
      editor.onIntent(CarIntent.Save)
      runCurrent()
      assertEquals("Polo", editor.stateFlow.value.form.model)
      assertEquals("p2", editor.stateFlow.value.form.personId)
      assertTrue(_fixture.repository.created.isEmpty())

      release.complete(Result.success("/images/new.jpg"))
      runCurrent()
      assertEquals(CarEditorMode.Ready, editor.stateFlow.value.mode)
      assertEquals(listOf("/images/camera.jpg", "/images/new.jpg"),
         editor.stateFlow.value.form.imagePaths)
   }

   private fun CarViewModel.withValidInput(): CarViewModel = apply {
      onIntent(CarIntent.ManufacturerChanged("VW"))
      onIntent(CarIntent.ModelChanged("Golf"))
      onIntent(CarIntent.SellerChanged("p1"))
      onIntent(CarIntent.CameraImageTaken("/images/camera.jpg"))
   }
}
