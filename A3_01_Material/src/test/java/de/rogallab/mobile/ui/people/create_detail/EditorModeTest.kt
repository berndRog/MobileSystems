package de.rogallab.mobile.ui.people.create_detail

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorModeTest {
   private val _editingIntents = listOf(
      PersonIntent.FirstNameChange("Ada"),
      PersonIntent.LastNameChange("Lovelace"),
      PersonIntent.EmailChange("ada@example.test"),
      PersonIntent.PhoneChange("12345"),
      PersonIntent.Save,
   )

   private val _allIntents = _editingIntents + listOf(
      PersonIntent.Cancel,
      PersonIntent.RetryLoad,
   )

   @Test
   fun loadingRejectsAllIntents() {
      assertEquals(emptyList<PersonIntent>(), _allIntents.filter(EditorMode.Loading::allows))
   }

   @Test
   fun notFoundAllowsCancelAndRetry() {
      val mode = EditorMode.LoadFailed(PersonLoadFailure.NotFound("Person not found"))
      assertEquals(listOf(PersonIntent.Cancel, PersonIntent.RetryLoad), _allIntents.filter(mode::allows))
   }

   @Test
   fun failedLoadAllowsCancelAndRetry() {
      val mode = EditorMode.LoadFailed(PersonLoadFailure.Failed("Could not load person"))
      assertEquals(listOf(PersonIntent.Cancel, PersonIntent.RetryLoad), _allIntents.filter(mode::allows))
   }

   @Test
   fun readyAllowsEditingAndCancel() {
      assertEquals(_editingIntents + PersonIntent.Cancel, _allIntents.filter(EditorMode.Ready::allows))
   }

   @Test
   fun savingRejectsAllIntents() {
      assertEquals(emptyList<PersonIntent>(), _allIntents.filter(EditorMode.Saving::allows))
   }
}
