package de.rogallab.mobile.ui.people.create_update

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
   private val _fieldChanges = listOf(
      PersonIntent.FirstNameChange("Ada"),
      PersonIntent.LastNameChange("Lovelace"),
      PersonIntent.EmailChange("ada@example.test"),
      PersonIntent.PhoneChange("12345"),
   )

   private val _editingIntents = _fieldChanges + listOf(
      PersonIntent.Save,
      PersonIntent.GalleryImageSelected(Uri.parse("content://gallery/ada")),
      PersonIntent.CameraImageTaken("photo.jpg"),
      PersonIntent.ImageFailed("Could not import image"),
      PersonIntent.RemoveImage,
      PersonIntent.CarsRequested,
   )

   private val _allIntents = _editingIntents + listOf(
      PersonIntent.Cancel,
      PersonIntent.RetryLoad,
   )

   @Test
   fun loadingAllowsOnlyCancel() {
      assertEquals(listOf(PersonIntent.Cancel), _allIntents.filter(PersonEditorMode.Loading::allows))
   }

   @Test
   fun notFoundAllowsOnlyCancel() {
      val mode = PersonEditorMode.LoadFailed(PersonLoadFailure.NotFound("Person not found"))
      assertEquals(listOf(PersonIntent.Cancel), _allIntents.filter(mode::allows))
   }

   @Test
   fun failedLoadAllowsCancelAndRetry() {
      val mode = PersonEditorMode.LoadFailed(PersonLoadFailure.Failed("Could not load person"))
      assertEquals(listOf(PersonIntent.Cancel, PersonIntent.RetryLoad), _allIntents.filter(mode::allows))
   }

   @Test
   fun readyAllowsEditingAndCancel() {
      assertEquals(_editingIntents + PersonIntent.Cancel, _allIntents.filter(PersonEditorMode.Ready::allows))
   }

   @Test
   fun importingImageAllowsOnlyFieldChangesAndCancel() {
      assertEquals(
         _fieldChanges + PersonIntent.Cancel,
         _allIntents.filter(PersonEditorMode.ImportingImage::allows),
      )
   }

   @Test
   fun savingRejectsAllIntents() {
      assertEquals(emptyList<PersonIntent>(), _allIntents.filter(PersonEditorMode.Saving::allows))
   }
}
