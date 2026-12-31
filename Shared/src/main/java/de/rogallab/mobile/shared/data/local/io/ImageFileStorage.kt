package de.rogallab.mobile.shared.data.local.io

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import de.rogallab.mobile.shared.domain.images.CameraImageFile
import de.rogallab.mobile.shared.domain.images.IImageFileStorage
import de.rogallab.mobile.shared.domain.images.ImageFileFormat
import de.rogallab.mobile.shared.domain.utilities.resultOf
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Verwaltet Bilddateien in einem Unterverzeichnis von Context.filesDir.
 * Beim Bestätigen einer Kameraaufnahme prüft die Klasse den kanonischen
 * Pfad und die Dateigröße. Löschaufrufe arbeiten direkt mit dem vom Aufrufer
 * übergebenen Pfad.
 *
 * @param context Android-Context, von dem nur der Application
 *    Context gehalten wird.
 * @param _directoryName Unterverzeichnis von Context.filesDir.
 * @param _ioDispatcher Dispatcher für blockierende Dateioperationen.
 * @param _fileProviderAuthority Authority des registrierten FileProviders
 *    für die Kamera-URI.
 */
class ImageFileStorage(
   context: Context,
   private val _directoryName: String,
   private val _ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
   private val _fileProviderAuthority: String = "${context.packageName}.fileprovider",
) : IImageFileStorage {

   // Application Context: keine Referenz auf eine kurzlebige Activity
   private val _appContext = context.applicationContext

   // lesbare Content-URI (Picker, MediaStore, Provider) → private App-Datei
   override suspend fun copyImageToAppStorage(
      sourceUri: Uri
   ): Result<String> =
      withContext(_ioDispatcher) {

         // Dateifehler als Result; Cancellation weiter
         resultOf(block = {

            // Die Zieldatei erhält eine zur Quelle passende Endung.
            val targetFile = createImageFile(
               extension = determineSourceExtension(sourceUri),
            )

            try {
               // ContentResolver öffnet die Quelle; use schließt beide Streams
               _appContext.contentResolver
                  .openInputStream(sourceUri)
                  ?.use { inputStream ->
                     targetFile.outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                     }
                  }
                  ?: error("The selected image could not be opened: $sourceUri")

               // Eine leere Zieldatei zählt als fehlgeschlagene Kopie.
               check(targetFile.length() > 0L) {
                  "The copied image file is empty: ${targetFile.absolutePath}"
               }

               // Room speichert den absoluten Pfad; URI-Recht danach unnötig
               targetFile.absolutePath
            }
            catch (throwable: Throwable) {
               // Fehler: unvollständige Kopie löschen
               targetFile.delete()
               throw throwable
            }
         })
      }

   // TakePicture: private JPEG-Datei + FileProvider-URI
   override suspend fun createCameraImageFile(): Result<CameraImageFile> =
      withContext(_ioDispatcher) {
         resultOf(block = {

            // Die Kamera-App schreibt später in diese zunächst leere Datei.
            val imageFile = createImageFile(
               extension = JPEG_EXTENSION,
            )

            try {
               // FileProvider: Content-URI als Ziel für TakePicture
               val contentUri = FileProvider.getUriForFile(
                  _appContext,
                  _fileProviderAuthority,
                  imageFile,
               )

               CameraImageFile(
                  imagePath = imageFile.absolutePath,
                  contentUri = contentUri,
               )
            }
            catch (throwable: Throwable) {
               // URI scheitert: vorbereitete Datei löschen
               imageFile.delete()
               throw throwable
            }
         })
      }

   // Erzeugt eine leere private JPEG-Datei, etwa für CameraX ImageCapture.
   override suspend fun createPrivateImageFile(): Result<String> =
      withContext(_ioDispatcher) {
         resultOf(block = { createImageFile(extension = JPEG_EXTENSION).absolutePath })
      }


   // nach der Aufnahme: Datei nicht leer → kanonischer absoluter Pfad
   override suspend fun confirmCameraImageFile(imagePath: String): Result<String> =
      withContext(_ioDispatcher) {
         resultOf(block = {

            // kanonisch: ".." und Links aufgelöst, Pfad im Bildverzeichnis prüfen
            val storageDirectory = createStorageDirectory().canonicalFile
            val imageFile = File(imagePath).canonicalFile

            // abschließender Trenner schließt Nachbarn aus (images2 neben images)
            check(
               imageFile.path.startsWith(
                  "${storageDirectory.path}${File.separator}",
               )
            ) {
               "The camera image is outside the configured storage directory."
            }

            // Das Ziel muss eine reguläre Datei sein.
            check(imageFile.isFile) {
               "The camera image does not exist: $imagePath"
            }

            // Abbruch oder Kamerafehler: Datei kann leer sein
            check(imageFile.length() > 0L) {
               "The camera image is empty: $imagePath"
            }

            imageFile.absolutePath
         })
      }

   // Drawable-Ressource → Bilddatei im privaten App-Verzeichnis
   override suspend fun saveDrawableToAppStorage(
      drawableResId: Int,
      fileName: String,
      format: ImageFileFormat,
      quality: Int,
   ): Result<String> =
      withContext(_ioDispatcher) {
         resultOf(block = {

            // Kompression: Qualität nur 0..100
            require(quality in 0..100) {
               "Image quality must be between 0 and 100."
            }

            // Dateiname ohne Pfad; Endung aus dem Bildformat
            val safeFileName = normalizeFileName(
               fileName = fileName,
               requiredExtension = format.extension,
            )

            // Eine fehlende Drawable-Ressource bricht das Speichern ab.
            val drawable = ContextCompat.getDrawable(
               _appContext,
               drawableResId,
            ) ?: error(
               "Drawable resource $drawableResId could not be loaded."
            )

            // Kompression braucht Bitmap; andere Drawables erst rendern
            val bitmap = drawableToBitmap(drawable)

            val targetFile = File(
               createStorageDirectory(),
               safeFileName,
            )

            try {
               // Das gewählte Format bestimmt die Kodierung der Zieldatei.
               FileOutputStream(targetFile).use { outputStream ->
                  check(
                     bitmap.compress(
                        format.toBitmapCompressFormat(),
                        quality,
                        outputStream,
                     )
                  ) {
                     "The drawable could not be written to ${targetFile.absolutePath}."
                  }
               }

               targetFile.absolutePath
            }
            catch (throwable: Throwable) {
               // Teildatei nach Fehler löschen
               targetFile.delete()
               throw throwable
            }
         })
      }

   // Datei löschen; fehlt sie, gilt das als Erfolg
   override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> =
      withContext(_ioDispatcher) {
         resultOf(block = {

            // null und leere Pfade bezeichnen keine zu löschende Datei.
            val path = imagePath?.takeUnless(String::isBlank)
               ?: return@resultOf Unit

            val imageFile = File(path)

            // schon entfernt: nichts zu tun
            check(!imageFile.exists() || imageFile.delete()) {
               "The image file could not be deleted: $path"
            }
         })
      }

   // Erzeugt eine leere Bilddatei mit einer UUID als Namen.
   private fun createImageFile(extension: String): File =
      File(
         createStorageDirectory(),
         "${UUID.randomUUID()}$extension",
      ).apply {
         check(createNewFile()) {
            "The image file could not be created: $absolutePath"
         }
      }

   // Legt das private Bildverzeichnis beim ersten Zugriff an.
   private fun createStorageDirectory(): File =
      File(
         _appContext.filesDir,
         _directoryName,
      ).apply {
         check(exists() || mkdirs()) {
            "The image directory could not be created: $absolutePath"
         }
      }

   // Leitet aus einer Content-URI eine geeignete Dateiendung ab.
   private fun determineSourceExtension(sourceUri: Uri): String {

      // Ein bekannter MIME-Typ muss ein Bild bezeichnen.
      val mimeType = _appContext.contentResolver.getType(sourceUri)

      if (mimeType != null)
         require(mimeType.startsWith("image/")) {
            "The selected content is not an image: $mimeType"
         }

      // Wenn möglich liefert der MIME-Typ die Dateiendung.
      val mimeExtension = mimeType
         ?.let { imageMimeType ->
            MimeTypeMap
               .getSingleton()
               .getExtensionFromMimeType(imageMimeType)
         }
         ?.normalizeExtension()

      if (mimeExtension != null)
         return mimeExtension

      // Sonst kann das letzte URI-Pfadsegment eine plausible Endung liefern.
      val pathExtension = sourceUri.lastPathSegment
         ?.substringAfterLast(
            '.',
            missingDelimiterValue = "",
         )
         ?.takeIf { extension ->
            extension.length in 2..5 &&
               extension.all { character ->
                  character.isLetterOrDigit()
               }
         }
         ?.normalizeExtension()

      // Ohne Hinweis auf das konkrete Format bleibt die neutrale Endung .img.
      return pathExtension ?: IMAGE_EXTENSION
   }

   // nur Dateiname ohne Pfad; Endung aus dem Bildformat
   private fun normalizeFileName(
      fileName: String,
      requiredExtension: String,
   ): String {

      // File(...).name liefert nur den letzten Teil eines Pfads.
      val safeName = File(fileName).name

      require(safeName.isNotBlank()) {
         "The image file name must not be blank."
      }

      // abweichend von der Eingabe: Name enthielt einen Pfad
      require(safeName == fileName) {
         "The image file name must not contain a path."
      }

      // Die neue Endung ersetzt eine bereits vorhandene.
      val baseName = safeName.substringBeforeLast(
         '.',
         missingDelimiterValue = safeName,
      )

      return "$baseName$requiredExtension"
   }

   // Stellt eine Bitmap bereit, die sich als Bilddatei schreiben lässt.
   private fun drawableToBitmap(drawable: Drawable): Bitmap {

      // Enthält das Drawable bereits eine Bitmap, wird sie direkt verwendet.
      if (drawable is BitmapDrawable && drawable.bitmap != null)
         return drawable.bitmap

      // Vektor- und andere Drawables: neue Bitmap als Zeichenfläche
      val bitmap = Bitmap.createBitmap(
         drawable.intrinsicWidth.coerceAtLeast(1),
         drawable.intrinsicHeight.coerceAtLeast(1),
         Bitmap.Config.ARGB_8888,
      )

      val canvas = Canvas(bitmap)

      drawable.setBounds(
         0,
         0,
         canvas.width,
         canvas.height,
      )
      drawable.draw(canvas)

      return bitmap
   }

   // Ordnet das fachliche Bildformat einem Android-Kompressionsformat zu.
   private fun ImageFileFormat.toBitmapCompressFormat(): Bitmap.CompressFormat =
      when (this) {
         ImageFileFormat.Jpeg ->
            Bitmap.CompressFormat.JPEG

         ImageFileFormat.Png ->
            Bitmap.CompressFormat.PNG

         ImageFileFormat.Webp ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
               Bitmap.CompressFormat.WEBP_LOSSLESS
            else {
               @Suppress("DEPRECATION")
               Bitmap.CompressFormat.WEBP
            }
      }

   // Schreibt Endungen klein und verwendet für JPEG-Dateien einheitlich ".jpg".
   private fun String.normalizeExtension(): String {
      val normalized = lowercase()

      return when (normalized) {
         "jpeg" -> JPEG_EXTENSION
         else -> ".$normalized"
      }
   }

   companion object {
      private const val JPEG_EXTENSION = ".jpg"

      // Fallback, wenn das Quellformat unbekannt ist
      private const val IMAGE_EXTENSION = ".img"
   }
}

/*
 * Didaktik
 * Über das Interface IImageFileStorage nutzen mehrere Apps denselben
 * Dateizugriff. Im Test ersetzt ihn ein Fake. Den Dispatcher für I/O
 * wählt der Aufrufer.
 *
 * use schließt die Streams auch bei Fehlern. Scheitert das Kopieren, löscht
 * die Implementierung eine schon angelegte Datei.
 *
 * Eine Content-URI erlaubt einer anderen App einen kontrollierten Zugriff.
 * Den absoluten Pfad der eigenen Datei speichert die App nach dem Kopieren
 * in Room.
 *
 * canonicalFile löst Links und relative Teile eines Pfads auf. So prüft die
 * Implementierung bei einem Kamerabild, ob es im erlaubten Verzeichnis liegt.
 *
 * MIME-Typ und Dateiendung haben verschiedene Aufgaben. Das Format der Quelle
 * liefert, wenn möglich, der ContentResolver.
 *
 * Lernziele
 * - Sie können Bilder sicher in den privaten Speicher kopieren.
 * - Sie können Content-URI und Dateipfad unterscheiden.
 */