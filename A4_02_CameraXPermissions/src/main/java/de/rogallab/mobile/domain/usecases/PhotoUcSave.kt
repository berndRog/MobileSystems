package de.rogallab.mobile.domain.usecases

import android.net.Uri
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.IImageMediaStore
import de.rogallab.mobile.shared.domain.utilities.Alog

/**
 * Ein privat aufgenommenes Foto in der gemeinsamen Galerie veröffentlichen.
 *
 * Private Datei prüfen, in den MediaStore exportieren und anschließend stets die
 * private Kopie entfernen, unabhängig vom Exporterfolg.
 */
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
         // Eine abgebrochene oder fehlgeschlagene Aufnahme kann eine leere Datei hinterlassen: zuerst prüfen.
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
         // Die private Datei wird nicht mehr benötigt.
         _imageFileStorage.deleteImageFromAppStorage(imagePath)
            .onFailure { Alog.e(TAG, "delete private image failed: ${it.message}") }
      }
   }

   companion object {
      private const val TAG = "<-PhotoUcSave"
   }
}