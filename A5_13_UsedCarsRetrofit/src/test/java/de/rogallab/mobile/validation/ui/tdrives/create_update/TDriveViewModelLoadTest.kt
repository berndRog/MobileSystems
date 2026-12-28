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
class TDriveViewModelLoadTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = TDriveEditorFixture()

   @After fun close() = _fixture.close()

   @Test fun repeatedRetriesKeepTheOriginalIdAndStartOnlyOneRead() = runTest(main.testDispatcher) {
      val ids = mutableListOf<String>()
      val retry = CompletableDeferred<TDrive?>()
      _fixture.repository.find = { id ->
         ids += id
         if (ids.size == 1) Result.failure(IllegalStateException("offline"))
         else Result.success(retry.await())
      }
      val vm = _fixture.open(id = "c1")
      runCurrent()
      val mode = vm.stateFlow.value.mode as TDriveEditorMode.LoadFailed
      assertTrue(mode.failure is TDriveLoadFailure.Failed)

      repeat(3) { vm.onIntent(TDriveIntent.RetryLoad) }
      runCurrent()
      assertEquals(listOf("c1", "c1"), ids)
      assertEquals(TDriveEditorMode.Loading, vm.stateFlow.value.mode)
      retry.complete(TDrive("c1", "p1", "car", kotlin.time.Instant.parse("2026-10-20T15:00:00Z"), false))
      runCurrent()
      assertEquals("c1", vm.stateFlow.value.form.id)
      assertEquals("car", vm.stateFlow.value.form.carId)
      assertEquals(TDriveEditorMode.Ready, vm.stateFlow.value.mode)
   }

   @Test fun clearingTheEditorCancelsItsPendingRead() = runTest(main.testDispatcher) {
      var cancelled = false
      _fixture.repository.find = {
         try { awaitCancellation() }
         finally { cancelled = true }
      }
      val vm = _fixture.open(id = "c1")
      runCurrent()
      _fixture.close()
      runCurrent()
      assertTrue(cancelled)
      assertEquals(TDriveEditorMode.Loading, vm.stateFlow.value.mode)
      assertTrue(_fixture.repository.updated.isEmpty())
   }
}
