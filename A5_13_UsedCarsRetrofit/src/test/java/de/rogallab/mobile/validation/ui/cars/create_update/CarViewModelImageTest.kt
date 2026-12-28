package de.rogallab.mobile.validation.ui.cars.create_update

import de.rogallab.mobile.ui.cars.create_update.*
import android.app.Application
import android.net.Uri
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.domain.repositories.ICarRepository
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.testing.CarEditorFixture
import de.rogallab.mobile.testing.MainDispatcherRule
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
   private val _fixture = CarEditorFixture()

   @After fun close() = _fixture.close()

   @Test fun removingAnImageChangesTheFormUntilSaveAndKeepsTheOtherUrls() = runTest(main.testDispatcher) {
      val a = "https://example.test/a.jpg"
      val b = "https://example.test/b.jpg"
      val car = Car(id = "c1", manufacturer = "VW", model = "Golf", personId = "p1", imagePaths = listOf(a, b))
      _fixture.repository.find = { Result.success(car) }
      val vm = _fixture.open(id = car.id)
      runCurrent()
      vm.onIntent(CarIntent.ImageRemoved(a))
      assertEquals(listOf(b), vm.stateFlow.value.form.imagePaths)
      assertTrue(_fixture.repository.updated.isEmpty())

      vm.effects.test {
         vm.onIntent(CarIntent.Save)
         assertEquals(CarEffect.Saved("VW Golf"), awaitItem())
         assertEquals(listOf(b), _fixture.repository.updated.single().imagePaths)
         assertTrue(_fixture.images.uploaded.isEmpty())
         assertTrue(_fixture.storage.deletedPaths.isEmpty())
      }
   }
}
