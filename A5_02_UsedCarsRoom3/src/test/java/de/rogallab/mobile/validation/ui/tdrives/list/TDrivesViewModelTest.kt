package de.rogallab.mobile.validation.ui.tdrives.list

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.ITDriveReadModel
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakeStringProvider
import de.rogallab.mobile.testing.FakeTDriveReadModel
import de.rogallab.mobile.testing.FakeTDriveRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.tdrives.list.TDrivesEffect
import de.rogallab.mobile.ui.tdrives.list.TDrivesIntent
import de.rogallab.mobile.ui.tdrives.list.TDrivesViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TDrivesViewModelTest {
   @get:Rule val main = MainDispatcherRule()
   private val store = ViewModelStore()
   private val strings = FakeStringProvider()
   private val repository = FakeTDriveRepository()
   private val drive = TDriveListItem(
      id = "d1",
      driverFullName = "Ada Lovelace",
      carDisplayName = "VW Golf",
      start = Instant.parse("2026-08-04T12:30:00Z"),
      isCompleted = false,
   )

   @After fun close() = store.clear()

   private fun open(
      readModel: ITDriveReadModel = FakeTDriveReadModel(listOf(drive)),
   ) = TDrivesViewModel(
      readModel = readModel,
      repository = repository,
      strings = strings,
      effectDelegate = EffectDelegate(),
      timing = AppTiming(delayRead = 0, delayWrite = 0),
   ).also { store.put("tDrives", it) }

   @Test fun failedObservationOffersRetry() = runTest(main.testDispatcher) {
      val drives = FakeTDriveReadModel(listOf(drive))
      var observations = 0
      val readModel = object : ITDriveReadModel {
         override fun observeListItems(): Flow<Result<List<TDriveListItem>>> = flow {
            if (++observations == 1) emit(Result.failure(IllegalStateException("offline")))
            else emitAll(drives.itemsFlow)
         }
      }
      val list = open(readModel)
      runCurrent()
      assertNotNull(list.stateFlow.value.loadFailure)

      list.onIntent(TDrivesIntent.RetryLoad)
      runCurrent()
      assertNull(list.stateFlow.value.loadFailure)
      assertEquals(listOf(drive), list.stateFlow.value.listItems)
      assertEquals(2, observations)
   }

   @Test fun requestAsksFirstAndDeletesNothing() = runTest(main.testDispatcher) {
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(TDrivesIntent.RequestRemove(drive.id))
         val effect = awaitItem() as TDrivesEffect.ConfirmRemove
         assertEquals(drive.id, effect.tDriveId)
         assertEquals(strings.getString(R.string.message_test_drive_remove_confirm), effect.message)
         assertTrue(repository.removed.isEmpty())
      }
   }

   @Test fun confirmedRemoveDeletesAndShowsASuccessMessage() = runTest(main.testDispatcher) {
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(TDrivesIntent.ConfirmRemove(drive.id))
         val message = awaitItem() as TDrivesEffect.ShowMessage
         assertEquals(strings.getString(R.string.message_test_drive_removed), message.message)
         assertEquals(listOf(drive.id), repository.removed)
      }
   }

   @Test fun rejectedRemoveShowsAnErrorAndKeepsTheTestDrive() = runTest(main.testDispatcher) {
      repository.removeResult = Result.failure(IllegalStateException("delete failed"))
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(TDrivesIntent.ConfirmRemove(drive.id))
         val error = awaitItem() as TDrivesEffect.ShowError
         assertEquals(strings.getString(R.string.error_test_drive_delete), error.message)
         assertTrue(repository.removed.isEmpty())
         assertEquals(listOf(drive), list.stateFlow.value.listItems)
      }
   }
}
