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
   private val _store = ViewModelStore()
   private val _strings = FakeStringProvider()
   private val _repository = FakeTDriveRepository()
   private val _drive = TDriveListItem(
      id = "d1",
      driverFullName = "Ada Lovelace",
      carDisplayName = "VW Golf",
      start = Instant.parse("2026-08-04T12:30:00Z"),
      isCompleted = false,
   )

   @After fun close() = _store.clear()

   private fun open(
      readModel: ITDriveReadModel = FakeTDriveReadModel(listOf(_drive)),
   ) = TDrivesViewModel(
      _readModel = readModel,
      _repository = _repository,
      _strings = _strings,
      effectDelegate = EffectDelegate(),
      _timing = AppTiming(delayRead = 0, delayWrite = 0),
   ).also { _store.put("tDrives", it) }

   @Test fun failedObservationOffersRetry() = runTest(main.testDispatcher) {
      val drives = FakeTDriveReadModel(listOf(_drive))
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
      assertEquals(listOf(_drive), list.stateFlow.value.listItems)
      assertEquals(2, observations)
   }

   @Test fun requestAsksFirstAndDeletesNothing() = runTest(main.testDispatcher) {
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(TDrivesIntent.RequestRemove(_drive.id))
         val effect = awaitItem() as TDrivesEffect.ConfirmRemove
         assertEquals(_drive.id, effect.tDriveId)
         assertEquals(_strings.getString(R.string.message_test_drive_remove_confirm), effect.message)
         assertTrue(_repository.removed.isEmpty())
      }
   }

   @Test fun confirmedRemoveDeletesAndShowsASuccessMessage() = runTest(main.testDispatcher) {
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(TDrivesIntent.ConfirmRemove(_drive.id))
         val message = awaitItem() as TDrivesEffect.ShowMessage
         assertEquals(_strings.getString(R.string.message_test_drive_removed), message.message)
         assertEquals(listOf(_drive.id), _repository.removed)
      }
   }

   @Test fun rejectedRemoveShowsAnErrorAndKeepsTheTestDrive() = runTest(main.testDispatcher) {
      _repository.removeResult = Result.failure(IllegalStateException("delete failed"))
      val list = open()
      runCurrent()
      list.effects.test {
         list.onIntent(TDrivesIntent.ConfirmRemove(_drive.id))
         val error = awaitItem() as TDrivesEffect.ShowError
         assertEquals(_strings.getString(R.string.error_test_drive_delete), error.message)
         assertTrue(_repository.removed.isEmpty())
         assertEquals(listOf(_drive), list.stateFlow.value.listItems)
      }
   }
}
