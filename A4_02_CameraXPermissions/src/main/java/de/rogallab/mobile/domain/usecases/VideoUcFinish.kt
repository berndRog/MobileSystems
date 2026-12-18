package de.rogallab.mobile.domain.usecases

import android.net.Uri
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.images.PendingVideo
import de.rogallab.mobile.shared.domain.utilities.Alog

class VideoUcFinish(
   private val _videoMediaStore: IVideoMediaStore,
) {
   suspend operator fun invoke(
      pendingVideo: PendingVideo,
      recordedSuccessfully: Boolean,
   ): Result<Uri> {

      // CameraX kann die Quelle beenden, bevor es Videodaten schreibt.
      val isEmpty = pendingVideo.fileDescriptor.statSize == 0L
      pendingVideo.close()

      if (!recordedSuccessfully || isEmpty) {
         _videoMediaStore.deleteVideoFromMediaStore(pendingVideo.uri)
            .onFailure {
               Alog.e(TAG, "discard video failed: ${it.message}")
            }
         val message =
            if (recordedSuccessfully) "The video file is empty." else "The recording failed."
         return Result.failure(IllegalStateException(message))
      }

      return _videoMediaStore.publishVideo(pendingVideo.uri)
         .onFailure {
            // A video that cannot be published must not stay hidden in the MediaStore.
            Alog.e(TAG, "publishVideo failed: ${it.message}")
            _videoMediaStore.deleteVideoFromMediaStore(pendingVideo.uri)
         }
   }

   companion object {
      private const val TAG = "<-VideoUcFinish"
   }
}