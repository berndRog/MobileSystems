package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Kapselt Bildoperationen für das private Dateiverzeichnis der App. Pfade für
 * erfolgreich angelegte oder bestätigte Dateien sind absolut. Dateioperationen
 * melden Fehler als Result und geben Cancellation weiter.
 */
interface IImageFileStorage {

   /**
    * Kopiert ein Bild aus einer lesbaren Content-URI
    * in die privaten App-Dateien.
    * @return Bei Erfolg der absolute Pfad der Kopie. Die Kopie ist vom weiteren
    *    Zugriff auf die Quelle unabhängig.
    */
   suspend fun copyImageToAppStorage(sourceUri: Uri): Result<String>

   /**
    * Bereitet eine leere private JPEG-Datei und ihre FileProvider-URI
    * für TakePicture vor. Die Kamera-App schreibt in diese Datei.
    * Der Aufrufer bestätigt das Ergebnis danach.
    */
   suspend fun createCameraImageFile(): Result<CameraImageFile>

   /**
    * Legt eine leere private JPEG-Datei an und liefert ihren absoluten Pfad.
    * Die Aufgabe, die Datei zu füllen, bleibt beim Aufrufer.
    */
   suspend fun createPrivateImageFile(): Result<String>

    /**
     * Prüft, ob [imagePath] eine vorhandene,
     * nicht leere Datei im konfigurierten Bildverzeichnis bezeichnet.
     * Liefert bei Erfolg den bestätigten absoluten Pfad.
     */
   suspend fun confirmCameraImageFile(imagePath: String): Result<String>

   /**
    * Speichert eine Drawable-Ressource im privaten Bildverzeichnis.
    * @param fileName Dateiname ohne Verzeichnisbestandteile.
    *    Das gewählte Format bestimmt die Endung.
    * @param quality Wert von 0 bis 100 für die Bitmap-Kompression.
    */
   suspend fun saveDrawableToAppStorage(
      drawableResId: Int,
      fileName: String,
      format: ImageFileFormat = ImageFileFormat.Png,
      quality: Int = 100,
   ): Result<String>

   /**
    * Löscht die Datei am übergebenen Pfad. Der Aufrufer liefert ausschließlich
    * Pfade zu privaten Bilddateien der App. Ein leerer Pfad oder eine fehlende
    * Datei gilt als erledigt.
    */
   suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit>
}
