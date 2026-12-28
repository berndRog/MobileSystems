package de.rogallab.mobile.validation.ui.tdrives.create_update

import de.rogallab.mobile.ui.tdrives.create_update.*
import android.app.Application
import app.cash.turbine.test
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.testing.TDriveEditorFixture
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.tdrives.create_update.TDriveEditorMode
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
class TDriveViewModelSaveTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = TDriveEditorFixture()

   @After fun close() = _fixture.close()

   @Test fun saveFreezesTheFormAndDisallowsFurtherWritesUntilNavigation() = runTest(main.testDispatcher) {
      val gate = CompletableDeferred<Unit>()
      var requests = 0
      val repository = object : ITDriveRepository by _fixture.repository {
         override suspend fun create(tDrive: TDrive): Result<Unit> {
            requests++
            gate.await()
            return _fixture.repository.create(tDrive)
         }
      }
      val vm = _fixture.open(repository = repository)
      runCurrent()
      vm.onIntent(TDriveIntent.PersonChanged("p1"))
      vm.onIntent(TDriveIntent.CarChanged("c1"))

      vm.effects.test {
         vm.onIntent(TDriveIntent.Save)
         vm.onIntent(TDriveIntent.CompletedChanged(true))
         vm.onIntent(TDriveIntent.Save)
         vm.onIntent(TDriveIntent.Cancel)
         runCurrent()
         assertEquals(1, requests)
         assertEquals(TDriveEditorMode.Saving, vm.stateFlow.value.mode)
         assertFalse(vm.stateFlow.value.form.isCompleted)
         expectNoEvents()

         gate.complete(Unit)
         assertEquals(TDriveEffect.Saved, awaitItem())
         vm.onIntent(TDriveIntent.Save)
         vm.onIntent(TDriveIntent.Cancel)
         runCurrent()
         assertEquals(1, requests)
         assertFalse(_fixture.repository.created.single().isCompleted)
         expectNoEvents()
      }
   }
}
