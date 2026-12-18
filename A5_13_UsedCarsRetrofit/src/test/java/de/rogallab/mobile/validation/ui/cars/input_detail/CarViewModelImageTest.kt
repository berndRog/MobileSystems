package de.rogallab.mobile.validation.ui.cars.input_detail

import de.rogallab.mobile.ui.cars.input_detail.*
import android.app.Application
import android.net.Uri
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.testing.CarEditorFixture
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.common.EditorMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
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
class CarViewModelImageTest {
   @get:Rule val main = MainDispatcherRule()
   private val fixture = CarEditorFixture()

   @After fun close() = fixture.close()

   @Test fun removingAnImageChangesTheFormUntilSaveAndKeepsTheOtherUrls() = runTest(main.testDispatcher) {
      val a = "https://example.test/a.jpg"
      val b = "https://example.test/b.jpg"
      val car = Car(id = "c1", manufacturer = "VW", model = "Golf", personId = "p1", imagePaths = listOf(a, b))
      fixture.repository.find = { Result.success(car) }
      val vm = fixture.open(id = car.id)
      runCurrent()
      vm.onIntent(CarIntent.ImageRemoved(a))
      assertEquals(listOf(b), vm.stateFlow.value.form.imagePaths)
      assertTrue(fixture.repository.updated.isEmpty())

      vm.effects.test {
         vm.onIntent(CarIntent.Save)
         assertEquals(CarEffect.Saved("VW Golf"), awaitItem())
         assertEquals(listOf(b), fixture.repository.updated.single().imagePaths)
         assertTrue(fixture.images.uploaded.isEmpty())
         assertTrue(fixture.storage.deletedPaths.isEmpty())
      }
   }
}
