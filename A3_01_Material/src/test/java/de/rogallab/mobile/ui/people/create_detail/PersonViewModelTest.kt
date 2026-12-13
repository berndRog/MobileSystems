package de.rogallab.mobile.ui.people.create_detail

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.shared.domain.IStringProvider
import de.rogallab.mobile.testing.FakePersonRepository
import de.rogallab.mobile.testing.MainDispatcherRule
import de.rogallab.mobile.ui.people.PersonValidator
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
            input, viewModel.stateFlow.value.person.firstName)
      }
   }

   @Test
   fun lastNameChange_preservesRawWhitespaceAndUpdatesState() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator)

      for (input in listOf(" Meyer", "Meyer ", "Meyer Schmidt", "  Meyer  Schmidt  ")) {
         viewModel.onIntent(PersonIntent.LastNameChange(input))

         assertEquals("The last name must preserve the raw input.",
            input, viewModel.stateFlow.value.person.lastName)
      }
   }

   @Test
   fun firstNameChange_acceptsEveryPrefixOfADoubleName() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator)
      val name = "Anna Lena"

      // Jeden Tastendruck prüfen, auch "Anna " vor dem nächsten Buchstaben.
      for (length in 0..name.length) {
         val input = name.take(length)
         viewModel.onIntent(PersonIntent.FirstNameChange(input))

         assertEquals("First-name input after $length characters.",
            input, viewModel.stateFlow.value.person.firstName)
      }
   }

   @Test
   fun lastNameChange_acceptsEveryPrefixOfADoubleName() {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator)
      val name = "Meyer Schmidt"

      // Das Trennzeichen in "Meyer " muss bis zur Eingabe des zweiten Namens erhalten bleiben.
      for (length in 0..name.length) {
         val input = name.take(length)
         viewModel.onIntent(PersonIntent.LastNameChange(input))

         assertEquals("Last-name input after $length characters.",
            input, viewModel.stateFlow.value.person.lastName)
      }
   }

   @Test
   fun save_validNewPersonCallsCreate() = runTest(mainDispatcherRule.testDispatcher) {
      val viewModel = PersonViewModel(null, repository, stringProvider, validator)
      viewModel.onIntent(PersonIntent.FirstNameChange("Ada"))
      viewModel.onIntent(PersonIntent.LastNameChange("Lovelace"))

      viewModel.onIntent(PersonIntent.Save)
      advanceUntilIdle()

      assertEquals(1, repository.created.size)
   }

   @Test
   fun existingPerson_isLoadedIntoState() = runTest(mainDispatcherRule.testDispatcher) {
      val person = Person(firstName = "Grace", lastName = "Hopper", id = "p1")
      repository.findResult = Result.success(person)

      val viewModel = PersonViewModel("p1", repository, stringProvider, validator)
      advanceUntilIdle()

      assertEquals(person, viewModel.stateFlow.value.person)
      assertFalse(viewModel.stateFlow.value.isLoading)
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
