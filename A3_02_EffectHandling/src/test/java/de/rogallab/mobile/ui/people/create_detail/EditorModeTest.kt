package de.rogallab.mobile.ui.people.create_detail

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorModeTest {
   private val editingIntents = listOf(
      PersonIntent.FirstNameChange("Ada"),
      PersonIntent.LastNameChange("Lovelace"),
      PersonIntent.EmailChange("ada@example.test"),
      PersonIntent.PhoneChange("12345"),
      PersonIntent.Save,
   )

   private val allIntents = editingIntents + listOf(
      PersonIntent.Cancel,
      PersonIntent.RetryLoad,
   )

   @Test
   fun loadingRejectsAllIntents() {
      assertEquals(emptyList<PersonIntent>(), allIntents.filter(EditorMode.Loading::allows))
   }

   @Test
   fun notFoundAllowsCancelAndRetry() {
      val mode = EditorMode.LoadFailed(PersonLoadFailure.NotFound("Person not found"))
      assertEquals(listOf(PersonIntent.Cancel, PersonIntent.RetryLoad), allIntents.filter(mode::allows))
   }

   @Test
   fun failedLoadAllowsCancelAndRetry() {
      val mode = EditorMode.LoadFailed(PersonLoadFailure.Failed("Could not load person"))
      assertEquals(listOf(PersonIntent.Cancel, PersonIntent.RetryLoad), allIntents.filter(mode::allows))
   }

   @Test
   fun readyAllowsEditingAndCancel() {
      assertEquals(editingIntents + PersonIntent.Cancel, allIntents.filter(EditorMode.Ready::allows))
   }

   @Test
   fun savingRejectsAllIntents() {
      assertEquals(emptyList<PersonIntent>(), allIntents.filter(EditorMode.Saving::allows))
   }
}
