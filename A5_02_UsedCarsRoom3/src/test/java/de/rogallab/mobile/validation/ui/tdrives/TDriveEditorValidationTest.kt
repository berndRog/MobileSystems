package de.rogallab.mobile.validation.ui.tdrives

import android.app.Application
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.repositories.ITDriveRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.testing.TDriveEditorFixture
import de.rogallab.mobile.ui.tdrives.create_update.TDriveEditorMode
import de.rogallab.mobile.ui.tdrives.create_update.TDriveEffect
import de.rogallab.mobile.ui.tdrives.create_update.TDriveIntent
import de.rogallab.mobile.ui.tdrives.create_update.TDriveLoadFailure
import de.rogallab.mobile.ui.tdrives.create_update.TDriveViewModel
import de.rogallab.mobile.ui.tdrives.create_update.toTDrive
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
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TDriveEditorValidationTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = TDriveEditorFixture()
   private val _drive = TDrive(
      id = "d1",
      personId = "p1",
      carId = "c1",
      start = Instant.parse("2026-08-04T12:30:00Z"),
      isCompleted = false,
   )

   @After fun close() = _fixture.close()

   @Test fun failedLoadOffersRetryAndRetryLoadsTheTestDrive() = runTest(main.testDispatcher) {
      _fixture.repository.find = { Result.failure(IllegalStateException("offline")) }
      val editor = _fixture.open(id = _drive.id)
      runCurrent()
      val mode = editor.stateFlow.value.mode as TDriveEditorMode.LoadFailed
      assertTrue(mode.failure is TDriveLoadFailure.Failed)
      // Input is blocked while the test drive is missing.
      editor.onIntent(TDriveIntent.CompletedChanged(true))
      assertFalse(editor.stateFlow.value.form.isCompleted)

      _fixture.repository.find = { Result.success(_drive) }
      editor.onIntent(TDriveIntent.RetryLoad)
      runCurrent()
      assertEquals(TDriveEditorMode.Ready, editor.stateFlow.value.mode)
      assertEquals("c1", editor.stateFlow.value.form.carId)
   }

   @Test fun missingTestDriveOffersNoRetry() = runTest(main.testDispatcher) {
      var calls = 0
      _fixture.repository.find = { calls++; Result.success(null) }
      val editor = _fixture.open(id = "missing")
      runCurrent()
      val mode = editor.stateFlow.value.mode as TDriveEditorMode.LoadFailed
      assertTrue(mode.failure is TDriveLoadFailure.NotFound)

      editor.onIntent(TDriveIntent.RetryLoad)
      runCurrent()
      assertEquals(1, calls)
      editor.effects.test {
         editor.onIntent(TDriveIntent.Cancel)
         assertEquals(TDriveEffect.Cancelled, awaitItem())
      }
   }

   @Test fun repeatedSaveWritesOnceAndCancelWaitsForTheWrite() = runTest(main.testDispatcher) {
      val release = CompletableDeferred<Unit>()
      var calls = 0
      val repository = object : ITDriveRepository by _fixture.repository {
         override suspend fun create(tDrive: TDrive): Result<Unit> {
            calls++
            release.await()
            return _fixture.repository.create(tDrive)
         }
      }
      val editor = _fixture.open(repository = repository).withValidInput()

      editor.effects.test {
         editor.onIntent(TDriveIntent.Save)
         assertEquals(TDriveEditorMode.Saving, editor.stateFlow.value.mode)
         editor.onIntent(TDriveIntent.Save)
         editor.onIntent(TDriveIntent.Cancel)
         editor.onIntent(TDriveIntent.CompletedChanged(true))
         runCurrent()
         assertEquals(1, calls)
         expectNoEvents()

         release.complete(Unit)
         assertEquals(TDriveEffect.Saved, awaitItem())
         assertFalse(_fixture.repository.created.single().isCompleted)
         editor.onIntent(TDriveIntent.Save)
         runCurrent()
         assertEquals(1, calls)
         expectNoEvents()
      }
   }

   // Room rejects a second test drive of the same car at the same start.
   // The editor then shows the general save error.
   @Test fun rejectedSaveKeepsTheInput() = runTest(main.testDispatcher) {
      _fixture.repository.createResult =
         Result.failure(IllegalStateException("UNIQUE constraint failed"))
      val editor = _fixture.open().withValidInput()
      val form = editor.stateFlow.value.form

      editor.effects.test {
         editor.onIntent(TDriveIntent.Save)
         val error = awaitItem() as TDriveEffect.ShowError
         assertEquals(_fixture.strings.getString(R.string.error_test_drive_save), error.message)
         assertEquals(TDriveEditorMode.Ready, editor.stateFlow.value.mode)
         assertEquals(form, editor.stateFlow.value.form)
         expectNoEvents()
      }
   }

   @Test fun bookedCarShowsTheBookedMessageAndKeepsTheInput() = runTest(main.testDispatcher) {
      val editor = _fixture.open().withValidInput()
      val form = editor.stateFlow.value.form
      // Another person drives the same car 20 minutes later.
      val start = form.toTDrive(TimeZone.currentSystemDefault()).start
      _fixture.repository.drives = listOf(
         TDrive("other", "p2", "c1", start + 20.minutes, isCompleted = false),
      )

      editor.effects.test {
         editor.onIntent(TDriveIntent.Save)
         val error = awaitItem() as TDriveEffect.ShowError
         // 14:50 is booked, so the car is free from 15:21 local time.
         assertEquals(
            _fixture.strings.getString(R.string.error_test_drive_car_booked, "04.08.2026 15:21"),
            error.message,
         )
         assertEquals(TDriveEditorMode.Ready, editor.stateFlow.value.mode)
         assertEquals(form, editor.stateFlow.value.form)
         assertTrue(_fixture.repository.created.isEmpty())
         expectNoEvents()
      }
   }

   @Test fun cancellationDuringLoadIsNoErrorMessage() = runTest(main.testDispatcher) {
      _fixture.repository.find = { throw CancellationException("load cancelled") }
      val editor = _fixture.open(id = _drive.id)

      editor.effects.test {
         runCurrent()
         assertEquals(TDriveEditorMode.Loading, editor.stateFlow.value.mode)
         expectNoEvents()
      }
   }

   @Test fun failedPeopleObservationOffersRetry() = runTest(main.testDispatcher) {
      _fixture.people.failingObservations = 1
      val editor = _fixture.open()
      runCurrent()
      assertNotNull(editor.stateFlow.value.peopleLoadFailure)
      assertFalse(editor.stateFlow.value.isPeopleLoading)
      // The car selection loads independently.
      assertEquals("c1", editor.stateFlow.value.cars.single().id)

      editor.onIntent(TDriveIntent.RetryPeople)
      runCurrent()
      assertNull(editor.stateFlow.value.peopleLoadFailure)
      assertEquals("p1", editor.stateFlow.value.people.single().id)
      assertEquals(2, _fixture.people.observations)
      assertEquals(1, _fixture.cars.observations)

      editor.onIntent(TDriveIntent.RetryPeople)
      runCurrent()
      assertEquals(2, _fixture.people.observations)
   }

   @Test fun failedCarsObservationOffersRetry() = runTest(main.testDispatcher) {
      _fixture.cars.failingObservations = 1
      val editor = _fixture.open()
      runCurrent()
      assertNotNull(editor.stateFlow.value.carsLoadFailure)
      assertFalse(editor.stateFlow.value.isCarsLoading)
      // The person selection loads independently.
      assertEquals("p1", editor.stateFlow.value.people.single().id)

      editor.onIntent(TDriveIntent.RetryCars)
      runCurrent()
      assertNull(editor.stateFlow.value.carsLoadFailure)
      assertEquals("c1", editor.stateFlow.value.cars.single().id)
      assertEquals(2, _fixture.cars.observations)
      assertEquals(1, _fixture.people.observations)

      editor.onIntent(TDriveIntent.RetryCars)
      runCurrent()
      assertEquals(2, _fixture.cars.observations)
   }

   private fun TDriveViewModel.withValidInput(): TDriveViewModel = apply {
      onIntent(TDriveIntent.PersonChanged("p1"))
      onIntent(TDriveIntent.CarChanged("c1"))
      onIntent(TDriveIntent.StartChanged("04.08.2026 14:30"))
   }
}
