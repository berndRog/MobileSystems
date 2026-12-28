package de.rogallab.mobile.ui.cars.create_update

import org.junit.Assert.assertEquals
import org.junit.Test

class CarEditorModeTest {
   private val _fieldChanges = listOf(
      CarIntent.ManufacturerChanged("VW"),
      CarIntent.ModelChanged("Golf"),
      CarIntent.PriceChanged("12000"),
      CarIntent.SellerChanged("p1"),
   )

   private val _editingIntents = _fieldChanges + listOf(
      CarIntent.Save,
      CarIntent.GalleryImagesSelected(emptyList()),
      CarIntent.CameraImageTaken("photo.jpg"),
      CarIntent.ImageRemoved("photo.jpg"),
      CarIntent.ImageFailed("Could not import image"),
   )

   private val _selectionRetries = listOf(CarIntent.RetryPeople)
   private val _cancelAndSelectionRetries = listOf(CarIntent.Cancel) + _selectionRetries
   private val _allIntents = _editingIntents + _cancelAndSelectionRetries + CarIntent.RetryLoad

   @Test
   fun loadingAllowsCancelAndSelectionRetries() {
      assertEquals(_cancelAndSelectionRetries, _allIntents.filter(CarEditorMode.Loading::allows))
   }

   @Test
   fun notFoundAllowsCancelAndSelectionRetries() {
      val mode = CarEditorMode.LoadFailed(CarLoadFailure.NotFound("Car not found"))
      assertEquals(_cancelAndSelectionRetries, _allIntents.filter(mode::allows))
   }

   @Test
   fun failedLoadAllowsCancelAndAllRetries() {
      val mode = CarEditorMode.LoadFailed(CarLoadFailure.Failed("Could not load car"))
      assertEquals(_cancelAndSelectionRetries + CarIntent.RetryLoad, _allIntents.filter(mode::allows))
   }

   @Test
   fun readyAllowsEditingCancelAndSelectionRetries() {
      assertEquals(
         _editingIntents + _cancelAndSelectionRetries,
         _allIntents.filter(CarEditorMode.Ready::allows),
      )
   }

   @Test
   fun importingImageAllowsOnlyFieldChangesCancelAndSelectionRetries() {
      assertEquals(
         _fieldChanges + _cancelAndSelectionRetries,
         _allIntents.filter(CarEditorMode.ImportingImage::allows),
      )
   }

   @Test
   fun savingAllowsOnlySelectionRetries() {
      assertEquals(_selectionRetries, _allIntents.filter(CarEditorMode.Saving::allows))
   }
}
