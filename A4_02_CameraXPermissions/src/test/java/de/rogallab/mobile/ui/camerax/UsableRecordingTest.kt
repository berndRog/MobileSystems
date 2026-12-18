package de.rogallab.mobile.ui.camerax

import androidx.camera.video.VideoRecordEvent.Finalize
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class UsableRecordingTest {
   @Test
   fun completedAndInactiveSourceRecordingsAreUsable() {
      assertTrue(isUsableRecording(Finalize.ERROR_NONE))
      assertTrue(isUsableRecording(Finalize.ERROR_SOURCE_INACTIVE))
   }

   @Test
   fun noDataEncodingFailureAndUnknownErrorAreUnusable() {
      assertFalse(isUsableRecording(Finalize.ERROR_NO_VALID_DATA))
      assertFalse(isUsableRecording(Finalize.ERROR_ENCODING_FAILED))
      assertFalse(isUsableRecording(Finalize.ERROR_UNKNOWN))
   }
}
