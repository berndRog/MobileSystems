package de.rogallab.mobile.validation.ui.people.create_update

import de.rogallab.mobile.AppTiming
import de.rogallab.mobile.ui.people.create_update.*

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PersonViewModelNormalizationTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val _repository = FakePersonRepository()
   private val _context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val _validator = PersonValidator(_context)
   private val _stringProvider = StringProvider(_context)

   @Test
   fun invalidSave_showsNormalizedValuesWithoutWriting() =
      runTest(mainDispatcherRule.testDispatcher) {
         val original = Person(
            firstName = "   ",
            lastName = "  Lovelace  ",
            email = " müller@example.de! ",
            phone = " +49abc123456 ",
            id = "person-1",
         )
         _repository.findResult = Result.success(original)
         val viewModel = PersonViewModel("person-1", _repository, _stringProvider, _validator, AppTiming(0, 0))
         advanceUntilIdle()

         viewModel.onIntent(PersonIntent.Save)

         assertEquals(original.toPersonForm().copy(
            firstName = "",
            lastName = "Lovelace",
            email = "mueller@example.de",
            phone = "+49123456",
         ), viewModel.stateFlow.value.form)
         assertFalse(viewModel.stateFlow.value.mode == EditorMode.Saving)
         advanceUntilIdle()
         assertTrue(_repository.created.isEmpty())
         assertTrue(_repository.updated.isEmpty())
      }

   @Test
   fun validSave_persistsTheNormalizedSnapshotShownInUi() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, AppTiming(0, 0))
         viewModel.onIntent(PersonIntent.FirstNameChange("  Ada  "))
         viewModel.onIntent(PersonIntent.LastNameChange("  Lovelace  "))
         viewModel.onIntent(PersonIntent.EmailChange(" müller@example.de! "))
         viewModel.onIntent(PersonIntent.PhoneChange(" +49abc123456 "))

         viewModel.onIntent(PersonIntent.Save)
         val snapshot = viewModel.stateFlow.value.form
         assertEquals("Ada", snapshot.firstName)
         assertEquals("Lovelace", snapshot.lastName)
         assertEquals("mueller@example.de", snapshot.email)
         assertEquals("+49123456", snapshot.phone)
         assertTrue(viewModel.stateFlow.value.mode == EditorMode.Saving)

         advanceUntilIdle()
         assertEquals(snapshot.toPerson(), _repository.created.single())
      }

   @Test
   fun save_trimsNameEdgesAndPreservesInternalWhitespaceInStateAndRepository() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, AppTiming(0, 0))
         viewModel.onIntent(PersonIntent.FirstNameChange("  Anna  Lena  "))
         viewModel.onIntent(PersonIntent.LastNameChange("  Meyer  Schmidt  "))
         val raw = viewModel.stateFlow.value.form
         assertEquals("  Anna  Lena  ", raw.firstName)
         assertEquals("  Meyer  Schmidt  ", raw.lastName)

         viewModel.onIntent(PersonIntent.Save)

         // The UI shows the normalized form before the queued write runs.
         val normalized = viewModel.stateFlow.value.form
         assertEquals("Anna  Lena", normalized.firstName)
         assertEquals("Meyer  Schmidt", normalized.lastName)
         assertTrue(_repository.created.isEmpty())

         advanceUntilIdle()

         assertEquals(normalized.toPerson(), _repository.created.single())
         assertTrue(normalized.id != viewModel.stateFlow.value.form.id)
         assertEquals("", viewModel.stateFlow.value.form.firstName)
         assertEquals("", viewModel.stateFlow.value.form.lastName)
         assertFalse(viewModel.stateFlow.value.mode == EditorMode.Saving)
      }

   @Test
   fun inputChanges_keepRawText() {
      val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, AppTiming(0, 0))

      // Typed character by character: "Anna " and "0511 " keep their space.
      for (name in listOf("Anna Lena", "Meyer Schmidt")) {
         for (length in 0..name.length) {
            val input = name.take(length)
            viewModel.onIntent(PersonIntent.FirstNameChange(input))
            viewModel.onIntent(PersonIntent.LastNameChange(input))
            assertEquals(input, viewModel.stateFlow.value.form.firstName)
            assertEquals(input, viewModel.stateFlow.value.form.lastName)
         }
      }

      val phone = "0511 123"
      for (length in 0..phone.length) {
         val input = phone.take(length)
         viewModel.onIntent(PersonIntent.PhoneChange(input))
         assertEquals(input, viewModel.stateFlow.value.form.phone)
      }

      viewModel.onIntent(PersonIntent.EmailChange("ada@example.org "))
      assertEquals("ada@example.org ", viewModel.stateFlow.value.form.email)
   }

   @Test
   fun save_mapsBlankOptionalInputToNull() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = PersonViewModel(null, _repository, _stringProvider, _validator, AppTiming(0, 0))
         viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
         viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
         viewModel.onIntent(PersonIntent.EmailChange("  "))
         viewModel.onIntent(PersonIntent.PhoneChange(""))

         viewModel.onIntent(PersonIntent.Save)
         advanceUntilIdle()

         assertEquals("", viewModel.stateFlow.value.form.email)
         assertEquals("", viewModel.stateFlow.value.form.phone)
         assertNull(_repository.created.single().email)
         assertNull(_repository.created.single().phone)
      }
}

/*
 * Save normalizes the whole form before validation and persistence. The UI
 * state shows the normalized snapshot, even if the validation fails. In that
 * case the repository is not called.
 *
 * Only the outer spaces of a name are removed. Inner spaces stay unchanged.
 */
