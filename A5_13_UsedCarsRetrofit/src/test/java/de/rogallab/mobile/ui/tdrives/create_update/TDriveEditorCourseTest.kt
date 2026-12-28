package de.rogallab.mobile.ui.tdrives.create_update

import android.app.Application
import app.cash.turbine.test
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.StartInPastException
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.testing.TDriveEditorFixture
import de.rogallab.mobile.ui.common.DateTimeText
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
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
class TDriveEditorCourseTest {
   @get:Rule val main = MainDispatcherRule()
   private val _fixture = TDriveEditorFixture()
   // The editor shows local time. Room stores the instant.
   private val _timeZone = TimeZone.currentSystemDefault()
   private val _start = LocalDateTime(2026, 8, 4, 14, 30)
   private val _drive = TDrive(
      id = "d1",
      personId = "p1",
      carId = "c1",
      start = _start.toInstant(_timeZone),
      isCompleted = false,
   )

   @After fun close() = _fixture.close()

   @Test fun loadsATestDriveAndBothSelections() = runTest(main.testDispatcher) {
      _fixture.repository.find = { Result.success(_drive) }
      val editor = _fixture.open(id = _drive.id)

      assertEquals(TDriveEditorMode.Loading, editor.stateFlow.value.mode)
      runCurrent()
      val state = editor.stateFlow.value
      assertEquals(TDriveEditorMode.Ready, state.mode)
      assertEquals("04.08.2026 14:30", state.form.startInput)
      assertEquals("p1", state.people.single().id)
      assertEquals("c1", state.cars.single().id)
   }

   @Test fun savesANewTestDriveWithSelectedPersonAndCar() = runTest(main.testDispatcher) {
      val editor = _fixture.open()
      runCurrent()
      // A new test drive suggests the next full hour.
      assertNotNull(DateTimeText.parseOrNull(editor.stateFlow.value.form.startInput))
      editor.onIntent(TDriveIntent.PersonChanged("p1"))
      editor.onIntent(TDriveIntent.CarChanged("c1"))
      editor.onIntent(TDriveIntent.StartChanged(" 04.08.2026 14:30 "))

      editor.effects.test {
         editor.onIntent(TDriveIntent.Save)
         assertEquals(TDriveEffect.Saved, awaitItem())
      }
      val saved = _fixture.repository.created.single()
      assertEquals("p1", saved.personId)
      assertEquals("c1", saved.carId)
      assertEquals(_drive.start, saved.start)
   }

   @Test fun savingAnExistingTestDriveUpdatesIt() = runTest(main.testDispatcher) {
      _fixture.repository.find = { Result.success(_drive) }
      val editor = _fixture.open(id = _drive.id)
      runCurrent()
      editor.onIntent(TDriveIntent.CompletedChanged(true))

      editor.effects.test {
         editor.onIntent(TDriveIntent.Save)
         assertEquals(TDriveEffect.Saved, awaitItem())
      }
      assertEquals(_drive.copy(isCompleted = true), _fixture.repository.updated.single())
      assertTrue(_fixture.repository.created.isEmpty())
   }

   @Test fun startInPastShowsTheMessageAndKeepsTheForm() = runTest(main.testDispatcher) {
      val editor = _fixture.open()
      runCurrent()
      editor.onIntent(TDriveIntent.PersonChanged("p1"))
      editor.onIntent(TDriveIntent.CarChanged("c1"))
      editor.onIntent(TDriveIntent.StartChanged("04.08.2026 14:30"))
      val form = editor.stateFlow.value.form
      _fixture.repository.createResult = Result.failure(StartInPastException())

      editor.effects.test {
         editor.onIntent(TDriveIntent.Save)
         val error = awaitItem() as TDriveEffect.ShowError
         assertEquals(
            _fixture.strings.getString(R.string.error_test_drive_start_in_past),
            error.message,
         )
         assertEquals(TDriveEditorMode.Ready, editor.stateFlow.value.mode)
         assertEquals(form, editor.stateFlow.value.form)
         expectNoEvents()
      }
   }

   @Test fun bookingRejectionShowsTheFreeLocalTimeAndKeepsTheForm() = runTest(main.testDispatcher) {
      val editor = _fixture.open()
      runCurrent()
      editor.onIntent(TDriveIntent.PersonChanged("p1"))
      editor.onIntent(TDriveIntent.CarChanged("c1"))
      val form = editor.stateFlow.value.form
      val freeFrom = LocalDateTime(2026, 8, 4, 15, 21).toInstant(TimeZone.currentSystemDefault())
      _fixture.repository.createResult =
         Result.failure(de.rogallab.mobile.domain.CarAlreadyBookedException(freeFrom))

      editor.effects.test {
         editor.onIntent(TDriveIntent.Save)
         val error = awaitItem() as TDriveEffect.ShowError
         assertEquals(
            _fixture.strings.getString(de.rogallab.mobile.R.string.error_test_drive_car_booked, "04.08.2026 15:21"),
            error.message,
         )
         assertEquals(TDriveEditorMode.Ready, editor.stateFlow.value.mode)
         assertEquals(form, editor.stateFlow.value.form)
         assertTrue(_fixture.repository.created.isEmpty())
         expectNoEvents()
      }
   }
}
