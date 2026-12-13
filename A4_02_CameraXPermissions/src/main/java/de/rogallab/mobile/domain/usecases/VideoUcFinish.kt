package de.rogallab.mobile.domain.usecases

import android.net.Uri
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.images.PendingVideo
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Schließt eine Videoaufnahme ab.
 *
 * Eine erfolgreiche Aufnahme veröffentlichen, eine fehlgeschlagene verwerfen, damit keine
 * verborgenen oder unvollständigen Einträge im MediaStore verbleiben.
 */
class VideoUcFinish(
   private val _videoMediaStore: IVideoMediaStore,
) {
   suspend operator fun invoke(
      pendingVideo: PendingVideo,
      recordedSuccessfully: Boolean,
   ): Result<Uri> {

      // Der Schreibvorgang ist beendet; der Descriptor wird nicht mehr benötigt.
      pendingVideo.close()

      if (!recordedSuccessfully) {
         _videoMediaStore.deleteVideoFromMediaStore(pendingVideo.uri)
            .onFailure {
               Alog.e(TAG, "discard video failed: ${it.message}")
            }
         return Result.failure(IllegalStateException("The recording failed."))
      }

      return _videoMediaStore.publishVideo(pendingVideo.uri)
         .onFailure {
            // Ein nicht veröffentlichbares Video darf nicht verborgen im MediaStore verbleiben.
            Alog.e(TAG, "publishVideo failed: ${it.message}")
            _videoMediaStore.deleteVideoFromMediaStore(pendingVideo.uri)
         }
   }

   companion object {
      private const val TAG = "<-VideoUcFinish"
   }
}