package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Stellt Bildoperationen für das private Dateiverzeichnis der App bereit.
 *
 * Die Schnittstelle liefert bewusst absolute Dateipfade. Diese können
 * ohne dauerhaften Zugriff auf die ursprüngliche Content-Uri in Room gespeichert werden.
 */
interface IImageFileStorage {

   // Kopiert ein Bild aus einer lesbaren Content-Uri in den privaten App-Speicher.
   // Die Uri kann vom Photo Picker, MediaStore, einem anderen
   // ContentProvider oder FileProvider stammen.
   suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String>

   // Erzeugt eine leere private JPEG-Datei und ihre FileProvider-Uri für TakePicture.
   suspend fun createCameraImageFile(): Result<CameraImageFile>

   // Erzeugt eine leere private JPEG-Datei, etwa als Ziel für CameraX ImageCapture.
   suspend fun createPrivateImageFile(): Result<String>

    // Prüft, ob eine Kamera-App eine nicht leere private Bilddatei geschrieben hat.
    // Der geprüfte absolute Pfad wird unverändert zurückgegeben.
   suspend fun confirmCameraImageFile(imagePath: String): Result<String>

   // Schreibt eine Drawable-Ressource in den privaten App-Speicher.
   suspend fun saveDrawableToAppStorage(
      drawableResId: Int,
      fileName: String,
      format: ImageFileFormat = ImageFileFormat.Png,
      quality: Int = 100,
   ): Result<String>

   // Löscht ein privates Bild. null, ein leerer oder ein fehlender Pfad gelten als Erfolg.
   suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit>
}
