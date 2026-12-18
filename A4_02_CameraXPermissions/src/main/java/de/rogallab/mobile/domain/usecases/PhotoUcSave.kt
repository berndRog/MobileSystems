package de.rogallab.mobile.domain.usecases

import android.net.Uri
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.IImageMediaStore
import de.rogallab.mobile.shared.domain.utilities.Alog

// Veröffentlicht ein privates Foto in der Galerie. Die private Kopie wird
// danach immer gelöscht, auch wenn der Export scheitert.
class PhotoUcSave(
   private val _imageFileStorage: IImageFileStorage,
   private val _imageMediaStore: IImageMediaStore,
) {
   suspend operator fun invoke(
      imagePath: String,
      groupName: String,
      fileName: String,
   ): Result<Uri> {
      try {
         // Eine gescheiterte Aufnahme kann eine leere Datei hinterlassen.
         val confirmedPath =
            _imageFileStorage.confirmCameraImageFile(imagePath)
               .getOrElse { return Result.failure(it) }

         return _imageMediaStore.exportImageToMediaStore(
            imagePath = confirmedPath,
            groupName = groupName,
            fileName = fileName,
         )
      }
      finally {
         // Die private Datei wird danach nicht mehr gebraucht.
         _imageFileStorage.deleteImageFromAppStorage(imagePath)
            .onFailure { Alog.e(TAG, "delete private image failed: ${it.message}") }
      }
   }

   companion object {
      private const val TAG = "<-PhotoUcSave"
   }
}

/*
 * Didaktik
 * Das Foto wird in zwei Schritten gespeichert. CameraX schreibt zuerst in
 * eine private Datei. Erst danach prüft der Use Case die Datei und exportiert
 * sie in den MediaStore. So erscheint nie ein halbes Bild in der Galerie.
 *
 * finally räumt in jedem Fall auf, auch bei Fehler und Cancellation.
 *
 * Lernziele
 * - Sie können eine Datei zweistufig speichern und sicher aufräumen.
 */
