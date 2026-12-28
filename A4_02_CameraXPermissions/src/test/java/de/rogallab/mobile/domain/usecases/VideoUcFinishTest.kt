package de.rogallab.mobile.domain.usecases

import android.net.Uri
import android.os.ParcelFileDescriptor
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.images.PendingVideo
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class VideoUcFinishTest {
   @get:Rule val folder = TemporaryFolder()

   private val _uri = Uri.parse("content://media/external/video/media/1")

   @Test
   fun usableRecording_closesDescriptorBeforePublishing() = runTest {
      openPendingVideo().use { pending ->
         val media = RecordingMediaStore(pending)
         val result = VideoUcFinish(media)(pending, recordedSuccessfully = true)

         assertEquals(_uri, result.getOrThrow())
         assertEquals(listOf("publish"), media.operations)
         assertFalse(pending.fileDescriptor.fileDescriptor.valid())
      }
   }

   @Test
   fun unusableRecording_closesDescriptorAndDiscardsEntry() = runTest {
      openPendingVideo().use { pending ->
         val media = RecordingMediaStore(pending)
         val result = VideoUcFinish(media)(pending, recordedSuccessfully = false)

         assertTrue(result.isFailure)
         assertEquals(listOf("delete"), media.operations)
         assertFalse(pending.fileDescriptor.fileDescriptor.valid())
      }
   }

   @Test
   fun publishFailure_closesDescriptorAndDiscardsEntryReturningOriginalFailure() = runTest {
      openPendingVideo().use { pending ->
         val failure = IOException("publish failed")
         val media = RecordingMediaStore(pending, _publishResult = Result.failure(failure))
         val result = VideoUcFinish(media)(pending, recordedSuccessfully = true)

         assertSame(failure, result.exceptionOrNull())
         assertEquals(listOf("publish", "delete"), media.operations)
         assertFalse(pending.fileDescriptor.fileDescriptor.valid())
      }
   }

   @Test
   fun usableFinalizeWithNoBytes_discardsEntryInsteadOfPublishing() = runTest {
      openPendingVideo(withData = false).use { pending ->
         val media = RecordingMediaStore(pending)
         val result = VideoUcFinish(media)(pending, recordedSuccessfully = true)

         assertTrue(result.isFailure)
         assertEquals(listOf("delete"), media.operations)
         assertFalse(pending.fileDescriptor.fileDescriptor.valid())
      }
   }

   private fun openPendingVideo(withData: Boolean = true): PendingVideo {
      val file = folder.newFile()
      if (withData) file.writeBytes(byteArrayOf(1))
      val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_WRITE)
      assertTrue(descriptor.fileDescriptor.valid())
      return PendingVideo(uri = _uri, fileDescriptor = descriptor)
   }

   private class RecordingMediaStore(
      private val _pending: PendingVideo,
      private val _publishResult: Result<Uri> = Result.success(_pending.uri),
   ) : IVideoMediaStore {
      val operations = mutableListOf<String>()

      override suspend fun createPendingVideo(
         groupName: String,
         fileName: String?,
      ): Result<PendingVideo> = error("The recording already exists")

      override suspend fun publishVideo(videoUri: Uri): Result<Uri> {
         assertEquals(_pending.uri, videoUri)
         assertFalse(_pending.fileDescriptor.fileDescriptor.valid())
         operations += "publish"
         return _publishResult
      }

      override suspend fun deleteVideoFromMediaStore(videoUri: Uri): Result<Unit> {
         assertEquals(_pending.uri, videoUri)
         assertFalse(_pending.fileDescriptor.fileDescriptor.valid())
         operations += "delete"
         return Result.success(Unit)
      }
   }
}
