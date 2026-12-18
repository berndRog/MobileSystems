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
class CarViewModelLoadTest {
   @get:Rule val main = MainDispatcherRule()
   private val fixture = CarEditorFixture()

   @After fun close() = fixture.close()

   @Test fun repeatedRetriesKeepTheOriginalIdAndStartOnlyOneRead() = runTest(main.testDispatcher) {
      val ids = mutableListOf<String>()
      val retry = CompletableDeferred<Car?>()
      fixture.repository.find = { id ->
         ids += id
         if (ids.size == 1) Result.failure(IllegalStateException("offline"))
         else Result.success(retry.await())
      }
      val vm = fixture.open(id = "c1")
      runCurrent()
      assertTrue(vm.stateFlow.value.loadFailure is CarLoadFailure.Failed)

      repeat(3) { vm.onIntent(CarIntent.RetryLoad) }
      runCurrent()
      assertEquals(listOf("c1", "c1"), ids)
      assertEquals(EditorMode.Loading, vm.stateFlow.value.mode)
      retry.complete(Car(id = "c1", manufacturer = "VW", model = "Golf"))
      runCurrent()
      assertEquals("c1", vm.stateFlow.value.form.id)
      assertEquals("Golf", vm.stateFlow.value.form.model)
      assertEquals(EditorMode.Ready, vm.stateFlow.value.mode)
   }

   @Test fun clearingTheEditorCancelsItsPendingRead() = runTest(main.testDispatcher) {
      var cancelled = false
      fixture.repository.find = {
         try { awaitCancellation() }
         finally { cancelled = true }
      }
      val vm = fixture.open(id = "c1")
      runCurrent()
      fixture.close()
      runCurrent()
      assertTrue(cancelled)
      assertNull(vm.stateFlow.value.loadFailure)
      assertTrue(fixture.repository.updated.isEmpty())
   }
}
