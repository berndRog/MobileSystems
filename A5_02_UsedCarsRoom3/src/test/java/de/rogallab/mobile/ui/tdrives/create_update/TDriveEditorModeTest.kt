package de.rogallab.mobile.ui.tdrives.create_update

import org.junit.Assert.assertEquals
import org.junit.Test

class TDriveEditorModeTest {
   private val _editingIntents = listOf(
      TDriveIntent.PersonChanged("p1"),
      TDriveIntent.CarChanged("c1"),
      TDriveIntent.StartChanged("04.08.2026 14:30"),
      TDriveIntent.CompletedChanged(true),
      TDriveIntent.Save,
   )

   private val _selectionRetries = listOf(TDriveIntent.RetryPeople, TDriveIntent.RetryCars)
   private val _cancelAndSelectionRetries = listOf(TDriveIntent.Cancel) + _selectionRetries
   private val _allIntents = _editingIntents + _cancelAndSelectionRetries + TDriveIntent.RetryLoad

   @Test
   fun loadingAllowsCancelAndSelectionRetries() {
      assertEquals(_cancelAndSelectionRetries, _allIntents.filter(TDriveEditorMode.Loading::allows))
   }

   @Test
   fun notFoundAllowsCancelAndSelectionRetries() {
      val mode = TDriveEditorMode.LoadFailed(TDriveLoadFailure.NotFound("Test drive not found"))
      assertEquals(_cancelAndSelectionRetries, _allIntents.filter(mode::allows))
   }

   @Test
   fun failedLoadAllowsCancelAndAllRetries() {
      val mode = TDriveEditorMode.LoadFailed(TDriveLoadFailure.Failed("Could not load test drive"))
      assertEquals(_cancelAndSelectionRetries + TDriveIntent.RetryLoad, _allIntents.filter(mode::allows))
   }

   @Test
   fun readyAllowsEditingCancelAndSelectionRetries() {
      assertEquals(
         _editingIntents + _cancelAndSelectionRetries,
         _allIntents.filter(TDriveEditorMode.Ready::allows),
      )
   }

   @Test
   fun savingAllowsOnlySelectionRetries() {
      assertEquals(_selectionRetries, _allIntents.filter(TDriveEditorMode.Saving::allows))
   }
}
