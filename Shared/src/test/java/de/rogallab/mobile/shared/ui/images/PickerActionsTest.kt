package de.rogallab.mobile.shared.ui.images

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickerActionsTest {

   @Test
   fun cameraPickerActions_exposesBusyStateAndInvokesTakePhoto() {
      var calls = 0
      val actions = CameraPickerActions(
         isBusy = true,
         takePhoto = { calls++ },
      )

      assertTrue(actions.isBusy)
      actions.takePhoto()
      assertEquals(1, calls)
   }
}
