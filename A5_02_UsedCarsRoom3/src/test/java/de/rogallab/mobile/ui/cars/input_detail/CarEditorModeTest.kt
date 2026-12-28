package de.rogallab.mobile.ui.cars.input_detail

import org.junit.Assert.assertEquals
import org.junit.Test

class CarEditorModeTest {
   private val fieldChanges = listOf(
      CarIntent.ManufacturerChanged("VW"),
      CarIntent.ModelChanged("Golf"),
      CarIntent.PriceChanged("12000"),
      CarIntent.SellerChanged("p1"),
   )

   private val editingIntents = fieldChanges + listOf(
      CarIntent.Save,
      CarIntent.GalleryImagesSelected(emptyList()),
      CarIntent.CameraImageTaken("photo.jpg"),
      CarIntent.ImageRemoved("photo.jpg"),
      CarIntent.ImageFailed("Could not import image"),
   )

   private val selectionRetries = listOf(CarIntent.RetryPeople)
   private val cancelAndSelectionRetries = listOf(CarIntent.Cancel) + selectionRetries
   private val allIntents = editingIntents + cancelAndSelectionRetries + CarIntent.RetryLoad

   @Test
   fun loadingAllowsCancelAndSelectionRetries() {
      assertEquals(cancelAndSelectionRetries, allIntents.filter(CarEditorMode.Loading::allows))
   }

   @Test
   fun notFoundAllowsCancelAndSelectionRetries() {
      val mode = CarEditorMode.LoadFailed(CarLoadFailure.NotFound("Car not found"))
      assertEquals(cancelAndSelectionRetries, allIntents.filter(mode::allows))
   }

   @Test
   fun failedLoadAllowsCancelAndAllRetries() {
      val mode = CarEditorMode.LoadFailed(CarLoadFailure.Failed("Could not load car"))
      assertEquals(cancelAndSelectionRetries + CarIntent.RetryLoad, allIntents.filter(mode::allows))
   }

   @Test
   fun readyAllowsEditingCancelAndSelectionRetries() {
      assertEquals(
         editingIntents + cancelAndSelectionRetries,
         allIntents.filter(CarEditorMode.Ready::allows),
      )
   }

   @Test
   fun importingImageAllowsOnlyFieldChangesCancelAndSelectionRetries() {
      assertEquals(
         fieldChanges + cancelAndSelectionRetries,
         allIntents.filter(CarEditorMode.ImportingImage::allows),
      )
   }

   @Test
   fun savingAllowsOnlySelectionRetries() {
      assertEquals(selectionRetries, allIntents.filter(CarEditorMode.Saving::allows))
   }
}
