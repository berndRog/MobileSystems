package de.rogallab.mobile.ui.people.create_detail

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.utilities.StringProvider
import de.rogallab.mobile.shared.ui.effects.EffectDelegate
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.PersonValidator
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

   private val repository = FakePersonRepository()
   private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
   private val validator = PersonValidator(context)
   private val stringProvider = StringProvider(context)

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
         repository.findResult = Result.success(original)
         val viewModel = PersonViewModel("person-1", repository, stringProvider, validator, EffectDelegate())
         advanceUntilIdle()

         viewModel.onIntent(PersonIntent.Save)

         assertEquals(original.copy(
            firstName = "",
            lastName = "Lovelace",
            email = "mueller@example.de",
            phone = "+49123456",
         ), viewModel.stateFlow.value.person)
         assertFalse(viewModel.stateFlow.value.isSaving)
         advanceUntilIdle()
         assertTrue(repository.created.isEmpty())
         assertTrue(repository.updated.isEmpty())
      }

   @Test
   fun validSave_persistsTheNormalizedSnapshotShownInUi() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate())
         viewModel.onIntent(PersonIntent.FirstNameChange("  Ada  "))
         viewModel.onIntent(PersonIntent.LastNameChange("  Lovelace  "))
         viewModel.onIntent(PersonIntent.EmailChange(" müller@example.de! "))
         viewModel.onIntent(PersonIntent.PhoneChange(" +49abc123456 "))

         viewModel.onIntent(PersonIntent.Save)
         val snapshot = viewModel.stateFlow.value.person
         assertEquals("Ada", snapshot.firstName)
         assertEquals("Lovelace", snapshot.lastName)
         assertEquals("mueller@example.de", snapshot.email)
         assertEquals("+49123456", snapshot.phone)
         assertTrue(viewModel.stateFlow.value.isSaving)

         advanceUntilIdle()
         assertEquals(snapshot, repository.created.single())
      }
   @Test fun nameChanges_preserveRawWhitespace() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate())
      for (input in listOf(" Anna", "Anna ", "Anna Lena", "  Anna  Lena  ")) {
         viewModel.onIntent(PersonIntent.FirstNameChange(input))
         viewModel.onIntent(PersonIntent.LastNameChange(input))
         assertEquals(input, viewModel.stateFlow.value.person.firstName)
         assertEquals(input, viewModel.stateFlow.value.person.lastName)
      }
   }

   @Test fun nameChanges_acceptEveryPrefixOfDoubleNames() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate())
      // Every prefix includes "Anna " before the first letter of the second name.
      for (name in listOf("Anna Lena", "Meyer Schmidt")) {
         for (length in 0..name.length) {
            val input = name.take(length)
            viewModel.onIntent(PersonIntent.FirstNameChange(input))
            viewModel.onIntent(PersonIntent.LastNameChange(input))
            assertEquals(input, viewModel.stateFlow.value.person.firstName)
            assertEquals(input, viewModel.stateFlow.value.person.lastName)
         }
      }
   }

   @Test fun save_trimsOnlyNameEdgesInUiStateAndPersistence() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate())
         viewModel.onIntent(PersonIntent.FirstNameChange("  Anna  Lena  "))
         viewModel.onIntent(PersonIntent.LastNameChange("  Meyer  Schmidt  "))

         viewModel.onIntent(PersonIntent.Save)

         val normalized = viewModel.stateFlow.value.person
         assertEquals("Anna  Lena", normalized.firstName)
         assertEquals("Meyer  Schmidt", normalized.lastName)
         assertTrue(repository.created.isEmpty())
         advanceUntilIdle()
         assertEquals(normalized, repository.created.single())
         assertEquals(normalized, viewModel.stateFlow.value.person)
      }

   @Test
   fun inputChanges_keepRawText() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate())

      // Typed character by character, "0511 " must keep its trailing space.
      val phone = "0511 123"
      for (length in 0..phone.length) {
         val input = phone.take(length)
         viewModel.onIntent(PersonIntent.PhoneChange(input))
         assertEquals(input, viewModel.stateFlow.value.person.phone)
      }

      viewModel.onIntent(PersonIntent.EmailChange("ada@example.org "))
      assertEquals("ada@example.org ", viewModel.stateFlow.value.person.email)
   }

   @Test
   fun save_mapsBlankOptionalInputToNull() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = PersonViewModel(null, repository, stringProvider, validator, EffectDelegate())
         viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
         viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))
         viewModel.onIntent(PersonIntent.EmailChange("  "))
         viewModel.onIntent(PersonIntent.PhoneChange(""))

         viewModel.onIntent(PersonIntent.Save)
         advanceUntilIdle()

         assertNull(viewModel.stateFlow.value.person.email)
         assertNull(viewModel.stateFlow.value.person.phone)
         assertNull(repository.created.single().email)
         assertNull(repository.created.single().phone)
      }
}


/*
 * Didaktik und Lernziele
 *
 * - Namenseingaben bleiben während des Tippens als Rohwerte im UiState.
 *   Der Zwischenstand "Anna " ist zum Eingeben von "Anna Lena" erforderlich.
 * - Erst Save entfernt äußere Leerzeichen und aktualisiert den UiState.
 *   Innere Leerzeichen bleiben erhalten. Die einfache Architektur bleibt bestehen.
 */
