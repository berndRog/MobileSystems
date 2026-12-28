package de.rogallab.mobile.ui.tdrives.input_detail

import org.junit.Assert.assertEquals
import org.junit.Test

class TDriveEditorModeTest {
   private val editingIntents = listOf(
      TDriveIntent.PersonChanged("p1"),
      TDriveIntent.CarChanged("c1"),
      TDriveIntent.StartChanged("04.08.2026 14:30"),
      TDriveIntent.CompletedChanged(true),
      TDriveIntent.Save,
   )

   private val selectionRetries = listOf(TDriveIntent.RetryPeople, TDriveIntent.RetryCars)
   private val cancelAndSelectionRetries = listOf(TDriveIntent.Cancel) + selectionRetries
   private val allIntents = editingIntents + cancelAndSelectionRetries + TDriveIntent.RetryLoad

   @Test
   fun loadingAllowsCancelAndSelectionRetries() {
      assertEquals(cancelAndSelectionRetries, allIntents.filter(TDriveEditorMode.Loading::allows))
   }

   @Test
   fun notFoundAllowsCancelAndSelectionRetries() {
      val mode = TDriveEditorMode.LoadFailed(TDriveLoadFailure.NotFound("Test drive not found"))
      assertEquals(cancelAndSelectionRetries, allIntents.filter(mode::allows))
   }

   @Test
   fun failedLoadAllowsCancelAndAllRetries() {
      val mode = TDriveEditorMode.LoadFailed(TDriveLoadFailure.Failed("Could not load test drive"))
      assertEquals(cancelAndSelectionRetries + TDriveIntent.RetryLoad, allIntents.filter(mode::allows))
   }

   @Test
   fun readyAllowsEditingCancelAndSelectionRetries() {
      assertEquals(
         editingIntents + cancelAndSelectionRetries,
         allIntents.filter(TDriveEditorMode.Ready::allows),
      )
   }

   @Test
   fun savingAllowsOnlySelectionRetries() {
      assertEquals(selectionRetries, allIntents.filter(TDriveEditorMode.Saving::allows))
   }
}
