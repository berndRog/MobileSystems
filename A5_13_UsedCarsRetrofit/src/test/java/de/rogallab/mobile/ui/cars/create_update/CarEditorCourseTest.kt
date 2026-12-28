package de.rogallab.mobile.ui.cars.create_update

import android.app.Application
import android.net.Uri
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.testing.CarEditorFixture
import de.rogallab.mobile.testing.MainDispatcherRule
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CarEditorCourseTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = CarEditorFixture()
   private val _golf = Car(manufacturer = "VW", model = "Golf", price = 12000,
      imagePaths = listOf("/images/golf.jpg"), id = "c1", personId = "p1")

   @After fun close() = _fixture.close()

   @Test fun loadsAnExistingCarAndThePeople() = runTest(main.testDispatcher) {
      _fixture.repository.find = { Result.success(_golf) }
      val editor = _fixture.open(id = _golf.id)

      assertEquals(CarEditorMode.Loading, editor.stateFlow.value.mode)
      runCurrent()
      assertEquals(CarEditorMode.Ready, editor.stateFlow.value.mode)
      assertEquals(_golf.toCarForm(), editor.stateFlow.value.form)
      assertEquals("p1", editor.stateFlow.value.people.single().id)
   }

   @Test fun savesANewCarWithSellerAndImage() = runTest(main.testDispatcher) {
      val editor = _fixture.open()
      runCurrent()
      editor.onIntent(CarIntent.ManufacturerChanged("VW"))
      editor.onIntent(CarIntent.ModelChanged("Golf"))
      editor.onIntent(CarIntent.PriceChanged("12000"))
      editor.onIntent(CarIntent.SellerChanged("p1"))
      editor.onIntent(CarIntent.CameraImageTaken("/images/camera.jpg"))

      editor.effects.test {
         editor.onIntent(CarIntent.Save)
         assertEquals(CarEffect.Saved("VW Golf"), awaitItem())
         val car = _fixture.repository.created.single()
         assertEquals("p1", car.personId)
         assertEquals(12000, car.price)
         assertEquals(listOf("/images/camera.jpg"), _fixture.images.uploaded)
         assertEquals(listOf(de.rogallab.mobile.testing.FakeImageRepository.IMAGE_URL), car.imagePaths)
      }
   }

   @Test fun cancelsWithoutPersisting() = runTest(main.testDispatcher) {
      val editor = _fixture.open()
      editor.effects.test {
         editor.onIntent(CarIntent.Cancel)
         assertEquals(CarEffect.Cancelled, awaitItem())
         assertTrue(_fixture.repository.created.isEmpty())
         assertTrue(_fixture.repository.updated.isEmpty())
      }
   }

   @Test fun addsSeveralImagesInOrder() = runTest(main.testDispatcher) {
      var copies = 0
      val storage = object : IImageFileStorage by _fixture.storage {
         override suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String> =
            Result.success("/images/gallery${++copies}.jpg")
      }
      val editor = _fixture.open(storage = storage)
      val uris = listOf(Uri.parse("content://g/1"), Uri.parse("content://g/2"))

      editor.onIntent(CarIntent.GalleryImagesSelected(uris))
      runCurrent()
      editor.onIntent(CarIntent.CameraImageTaken("/images/camera.jpg"))

      assertEquals(
         listOf("/images/gallery1.jpg", "/images/gallery2.jpg", "/images/camera.jpg"),
         editor.stateFlow.value.form.imagePaths,
      )
      // The first image is the primary image.
      assertEquals("/images/gallery1.jpg", editor.stateFlow.value.form.toCar().primaryImagePath)
   }
}
