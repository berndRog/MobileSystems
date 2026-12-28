package de.rogallab.mobile.ui.people.create_detail

import android.app.Application
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PersonEditorModeTest {
   private val fieldChanges = listOf(
      PersonIntent.FirstNameChange("Ada"),
      PersonIntent.LastNameChange("Lovelace"),
      PersonIntent.EmailChange("ada@example.test"),
      PersonIntent.PhoneChange("12345"),
   )

   private val editingIntents = fieldChanges + listOf(
      PersonIntent.Save,
      PersonIntent.GalleryImageSelected(Uri.parse("content://gallery/ada")),
      PersonIntent.CameraImageTaken("photo.jpg"),
      PersonIntent.ImageFailed("Could not import image"),
      PersonIntent.RemoveImage,
      PersonIntent.CarsRequested,
   )

   private val allIntents = editingIntents + listOf(
      PersonIntent.Cancel,
      PersonIntent.RetryLoad,
   )

   @Test
   fun loadingAllowsOnlyCancel() {
      assertEquals(listOf(PersonIntent.Cancel), allIntents.filter(PersonEditorMode.Loading::allows))
   }

   @Test
   fun notFoundAllowsOnlyCancel() {
      val mode = PersonEditorMode.LoadFailed(PersonLoadFailure.NotFound("Person not found"))
      assertEquals(listOf(PersonIntent.Cancel), allIntents.filter(mode::allows))
   }

   @Test
   fun failedLoadAllowsCancelAndRetry() {
      val mode = PersonEditorMode.LoadFailed(PersonLoadFailure.Failed("Could not load person"))
      assertEquals(listOf(PersonIntent.Cancel, PersonIntent.RetryLoad), allIntents.filter(mode::allows))
   }

   @Test
   fun readyAllowsEditingAndCancel() {
      assertEquals(editingIntents + PersonIntent.Cancel, allIntents.filter(PersonEditorMode.Ready::allows))
   }

   @Test
   fun importingImageAllowsOnlyFieldChangesAndCancel() {
      assertEquals(
         fieldChanges + PersonIntent.Cancel,
         allIntents.filter(PersonEditorMode.ImportingImage::allows),
      )
   }

   @Test
   fun savingRejectsAllIntents() {
      assertEquals(emptyList<PersonIntent>(), allIntents.filter(PersonEditorMode.Saving::allows))
   }
}
