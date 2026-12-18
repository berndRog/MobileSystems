package de.rogallab.mobile.domain.usecases

import android.net.Uri
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.images.PendingVideo
import de.rogallab.mobile.shared.domain.utilities.Alog

// Veröffentlicht ein fertiges Video oder verwirft eine unbrauchbare Aufnahme.
class VideoUcFinish(
   private val _videoMediaStore: IVideoMediaStore,
) {
   suspend operator fun invoke(
      pendingVideo: PendingVideo,
      recordedSuccessfully: Boolean,
   ): Result<Uri> {

      // CameraX kann die Quelle beenden, bevor es Videodaten schreibt.
      // Eine leere Datei gehört dann nicht in die Galerie.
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
            // Ein unsichtbarer Eintrag soll nicht liegen bleiben.
            Alog.e(TAG, "publishVideo failed: ${it.message}")
            _videoMediaStore.deleteVideoFromMediaStore(pendingVideo.uri)
         }
   }

   companion object {
      private const val TAG = "<-VideoUcFinish"
   }
}

/*
 * Didaktik
 * Der Recorder schreibt direkt in einen unsichtbaren MediaStore-Eintrag
 * (IS_PENDING). Videos sind groß, eine private Kopie würde den Speicher
 * doppelt belegen. Der Use Case entscheidet am Ende: veröffentlichen oder
 * löschen.
 *
 * Endet die Aufnahme durch Drehen oder Verlassen der App, kann das Video
 * trotzdem brauchbar sein. Das ViewModel meldet dann recordedSuccessfully.
 * Nur eine leere Datei wird zusätzlich verworfen.
 *
 * Lernziele
 * - Sie können erklären, wann ein Video veröffentlicht oder verworfen wird.
 */
