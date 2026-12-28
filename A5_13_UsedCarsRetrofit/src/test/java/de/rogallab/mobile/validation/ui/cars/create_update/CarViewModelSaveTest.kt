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
import de.rogallab.mobile.ui.cars.create_update.CarEditorMode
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
class CarViewModelSaveTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = CarEditorFixture()

   @After fun close() = _fixture.close()

   @Test fun saveFreezesTheFormAndDisallowsFurtherWritesUntilNavigation() = runTest(main.testDispatcher) {
      val gate = CompletableDeferred<Unit>()
      var requests = 0
      val repository = object : ICarRepository by _fixture.repository {
         override suspend fun create(car: Car): Result<Unit> {
            requests++
            gate.await()
            return _fixture.repository.create(car)
         }
      }
      val vm = _fixture.open(repository = repository)
      runCurrent()
      vm.onIntent(CarIntent.ManufacturerChanged("VW"))
      vm.onIntent(CarIntent.ModelChanged("Golf"))
      vm.onIntent(CarIntent.SellerChanged("p1"))
      vm.onIntent(CarIntent.CameraImageTaken("/images/camera.jpg"))

      vm.effects.test {
         vm.onIntent(CarIntent.Save)
         vm.onIntent(CarIntent.ModelChanged("Changed"))
         vm.onIntent(CarIntent.Save)
         vm.onIntent(CarIntent.Cancel)
         runCurrent()
         assertEquals(1, requests)
         assertEquals(CarEditorMode.Saving, vm.stateFlow.value.mode)
         assertEquals("Golf", vm.stateFlow.value.form.model)
         expectNoEvents()

         gate.complete(Unit)
         assertEquals(CarEffect.Saved("VW Golf"), awaitItem())
         vm.onIntent(CarIntent.Save)
         vm.onIntent(CarIntent.Cancel)
         runCurrent()
         assertEquals(1, requests)
         assertEquals("Golf", _fixture.repository.created.single().model)
         expectNoEvents()
      }
   }
}
