package de.rogallab.mobile.ui.people.create_detail

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(
   sdk = [35],
   application = Application::class,
)
class PersonViewModelTest {

   @get:Rule
   val mainDispatcherRule = MainDispatcherRule()

   private val repository = FakePersonRepository()
   private val validator =
      PersonValidator(ApplicationProvider.getApplicationContext())
   private val stringProvider = object : IStringProvider {
      override fun getString(resId: Int, vararg args: Any): String = "text-$resId"
   }

   @Test
   fun firstNameChange_preservesRawWhitespaceAndUpdatesState() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator)

      for (input in listOf(" Ada", "Ada ", "Anna Lena", "  Anna  Lena  ", "  Ada  ")) {
         viewModel.onIntent(PersonIntent.FirstNameChange(input))

         assertEquals("The first name must preserve the raw input.",
            input, viewModel.stateFlow.value.form.firstName)
      }
   }

   @Test
   fun lastNameChange_preservesRawWhitespaceAndUpdatesState() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator)

      for (input in listOf(" Meyer", "Meyer ", "Meyer Schmidt", "  Meyer  Schmidt  ")) {
         viewModel.onIntent(PersonIntent.LastNameChange(input))

         assertEquals("The last name must preserve the raw input.",
            input, viewModel.stateFlow.value.form.lastName)
      }
   }

   @Test
   fun firstNameChange_acceptsEveryPrefixOfADoubleName() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator)
      val name = "Anna Lena"

      // Check every keystroke, including "Anna " before the next letter is typed.
      for (length in 0..name.length) {
         val input = name.take(length)
         viewModel.onIntent(PersonIntent.FirstNameChange(input))

         assertEquals("First-name input after $length characters.",
            input, viewModel.stateFlow.value.form.firstName)
      }
   }

   @Test
   fun lastNameChange_acceptsEveryPrefixOfADoubleName() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator)
      val name = "Meyer Schmidt"

      // The separator in "Meyer " must survive until the second name is entered.
      for (length in 0..name.length) {
         val input = name.take(length)
         viewModel.onIntent(PersonIntent.LastNameChange(input))

         assertEquals("Last-name input after $length characters.",
            input, viewModel.stateFlow.value.form.lastName)
      }
   }

   @Test
   fun save_validatesAndMapsRawFormInputToANormalizedPerson() =
      runTest(mainDispatcherRule.testDispatcher) {
         val viewModel = PersonViewModel(null, repository, stringProvider, validator)
         viewModel.onIntent(PersonIntent.FirstNameChange("  Ada  "))
         viewModel.onIntent(PersonIntent.LastNameChange("  Lovelace  "))
         viewModel.onIntent(PersonIntent.EmailChange("   "))
         val raw = viewModel.stateFlow.value.form
         assertEquals("  Ada  ", raw.firstName)
         assertEquals("   ", raw.email)
         assertEquals(0, repository.created.size)

         viewModel.onIntent(PersonIntent.Save)
         val snapshot = viewModel.stateFlow.value.form
         assertEquals("Ada", snapshot.firstName)
         assertEquals("", snapshot.email)
         advanceUntilIdle()

         assertEquals(
            Person(
               firstName = "Ada",
               lastName = "Lovelace",
               email = null,
               phone = null,
               id = raw.id,
            ),
            repository.created.single(),
         )
      }

   @Test
   fun existingPerson_isLoadedIntoState() = runTest(mainDispatcherRule.testDispatcher) {
      val person = Person(firstName = "Grace", lastName = "Hopper", id = "p1")
      repository.findResult = Result.success(person)

      val viewModel = PersonViewModel("p1", repository, stringProvider, validator)
      advanceUntilIdle()

      assertEquals(person.toPersonForm(), viewModel.stateFlow.value.form)
      assertFalse(viewModel.stateFlow.value.mode == EditorMode.Loading)
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Eingabe-Intents übernehmen Rohwerte unverändert in den UI-State. Führende,
 *   nachgestellte und innere Leerzeichen gehören während der Eingabe zum Wert.
 * - Der Zwischenzustand "Anna " ist notwendig, um danach "Lena" anzuhängen.
 *   Deshalb prüfen die Tests jeden Präfix eines Doppelvor- und Doppelnachnamens.
 * - Diese synchronen Eingabetests prüfen keine Normalisierung. Erst Save darf
 *   die äußeren Leerzeichen entfernen; dafür gibt es separate Save-Tests.
 */
