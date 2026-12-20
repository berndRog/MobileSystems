package de.rogallab.mobile.ui.people.create_detail

import de.rogallab.mobile.shared.domain.utilities.Alog
import de.rogallab.mobile.ui.people.create_detail.mvi.PersonIntent
import de.rogallab.mobile.ui.people.create_detail.mvi.PersonViewModelMvi
import de.rogallab.mobile.ui.people.create_detail.mvvm.PersonViewModelMvvm
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PersonViewModelsTest {
   @Before fun setUp() { Alog.set(useAndroidLog = false) }
   @After fun tearDown() { Alog.reset() }

   @Test fun mvvm_preservesRawInputAndCancelClearsNames() {
      val viewModel = PersonViewModelMvvm()
      viewModel.changeFirstName("  Ada  ")
      viewModel.changeLastName("  Lovelace  ")

      assertEquals("  Ada  ", viewModel.stateFlow.value.form.firstName)
      assertEquals("  Lovelace  ", viewModel.stateFlow.value.form.lastName)

      viewModel.cancel()
      assertEquals("", viewModel.stateFlow.value.form.firstName)
      assertEquals("", viewModel.stateFlow.value.form.lastName)
   }

   @Test fun mvi_preservesRawInputAndCancelClearsNames() {
      val viewModel = PersonViewModelMvi()
      viewModel.onIntent(PersonIntent.FirstNameChange("  Ada  "))
      viewModel.onIntent(PersonIntent.LastNameChange("  Lovelace  "))

      assertEquals("  Ada  ", viewModel.stateFlow.value.form.firstName)
      assertEquals("  Lovelace  ", viewModel.stateFlow.value.form.lastName)

      viewModel.onIntent(PersonIntent.Cancel)
      assertEquals("", viewModel.stateFlow.value.form.firstName)
      assertEquals("", viewModel.stateFlow.value.form.lastName)
   }
   @Test fun mvvm_acceptsEveryPrefixOfDoubleNames() {
      val viewModel = PersonViewModelMvvm()
      // Includes the separator-only intermediate values "Anna " and "Meyer ".
      for (name in listOf("Anna Lena", "Meyer Schmidt", "  Anna  Lena  ")) {
         for (length in 0..name.length) {
            val input = name.take(length)
            viewModel.changeFirstName(input)
            viewModel.changeLastName(input)
            assertEquals(input, viewModel.stateFlow.value.form.firstName)
            assertEquals(input, viewModel.stateFlow.value.form.lastName)
         }
      }
   }

   @Test fun mvi_acceptsEveryPrefixOfDoubleNames() {
      val viewModel = PersonViewModelMvi()
      for (name in listOf("Anna Lena", "Meyer Schmidt", "  Anna  Lena  ")) {
         for (length in 0..name.length) {
            val input = name.take(length)
            viewModel.onIntent(PersonIntent.FirstNameChange(input))
            viewModel.onIntent(PersonIntent.LastNameChange(input))
            assertEquals(input, viewModel.stateFlow.value.form.firstName)
            assertEquals(input, viewModel.stateFlow.value.form.lastName)
         }
      }
   }

   @Test fun mvvm_saveTrimsOnlyNameEdgesInUiState() {
      val viewModel = PersonViewModelMvvm()
      viewModel.changeFirstName("  Anna  Lena  ")
      viewModel.changeLastName("  Meyer  Schmidt  ")

      viewModel.save()

      assertEquals("Anna  Lena", viewModel.stateFlow.value.form.firstName)
      assertEquals("Meyer  Schmidt", viewModel.stateFlow.value.form.lastName)
   }

   @Test fun mvi_saveTrimsOnlyNameEdgesInUiState() {
      val viewModel = PersonViewModelMvi()
      viewModel.onIntent(PersonIntent.FirstNameChange("  Anna  Lena  "))
      viewModel.onIntent(PersonIntent.LastNameChange("  Meyer  Schmidt  "))

      viewModel.onIntent(PersonIntent.Save)

      assertEquals("Anna  Lena", viewModel.stateFlow.value.form.firstName)
      assertEquals("Meyer  Schmidt", viewModel.stateFlow.value.form.lastName)
   }
   @Test fun personForm_trimsOnlyNameEdgesWhenConvertedToPerson() {
      val form = PersonForm(firstName = "  Anna  Lena ", lastName = "  Meyer  ")
      val person = form.toPerson()

      assertEquals("Anna  Lena", person.firstName)
      assertEquals("Meyer", person.lastName)
      assertEquals("  Anna  Lena ", form.firstName)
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
