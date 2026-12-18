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
 * @param directoryName Unterverzeichnis von Context.filesDir.
 * @param ioDispatcher Dispatcher für blockierende Dateioperationen.
 * @param fileProviderAuthority Authority des registrierten FileProviders
 *    für die Kamera-URI.
 */
class ImageFileStorage(
   context: Context,
   private val directoryName: String,
   private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
   private val fileProviderAuthority: String = "${context.packageName}.fileprovider",
) : IImageFileStorage {

   // Der Application Context vermeidet eine Referenz auf
   // eine kurzlebige Activity.
   private val appContext = context.applicationContext

   // Kopiert das gewählte Bild aus einer lesbaren Content-URI
   // in die privaten App-Dateien.
   // Die URI kann aus dem Photo Picker, dem MediaStore,
   // einem anderen ContentProvider oder einem FileProvider stammen.
   override suspend fun copyImageToAppStorage(
      sourceUri: Uri
   ): Result<String> =
      withContext(ioDispatcher) {

         // Dateifehler werden über Result gemeldet.
         // Cancellation wird weitergegeben.
         resultOf(block = {

            // Die Zieldatei erhält eine zur Quelle passende Endung.
            val targetFile = createImageFile(
               extension = determineSourceExtension(sourceUri),
            )

            try {
               // Der ContentResolver öffnet die Quelle.
               // use schließt beide Streams nach dem Kopieren.
               appContext.contentResolver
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

               // Room kann den absoluten Dateipfad speichern.
               // Die URI-Berechtigung wird danach nicht mehr benötigt.
               targetFile.absolutePath
            }
            catch (throwable: Throwable) {
               // Bei einem Fehler bleibt keine unvollständige Kopie zurück,
               // sofern sich die Datei löschen lässt.
               targetFile.delete()
               throw throwable
            }
         })
      }

   // Bereitet für TakePicture eine private JPEG-Datei samt
   // FileProvider-URI vor.
   override suspend fun createCameraImageFile(): Result<CameraImageFile> =
      withContext(ioDispatcher) {
         resultOf(block = {

            // Die Kamera-App schreibt später in diese zunächst leere Datei.
            val imageFile = createImageFile(
               extension = JPEG_EXTENSION,
            )

            try {
               // Der FileProvider macht die private Datei
               // über eine Content-URI erreichbar.
               // Die Kamera erhält die URI als Ziel im anschließenden
               // TakePicture-Aufruf.
               val contentUri = FileProvider.getUriForFile(
                  appContext,
                  fileProviderAuthority,
                  imageFile,
               )

               CameraImageFile(
                  imagePath = imageFile.absolutePath,
                  contentUri = contentUri,
               )
            }
            catch (throwable: Throwable) {
               // Scheitert die Erzeugung der URI, versucht die Methode,
               // die vorbereitete Datei zu löschen.
               imageFile.delete()
               throw throwable
            }
         })
      }

   // Erzeugt eine leere private JPEG-Datei, etwa für CameraX ImageCapture.
   override suspend fun createPrivateImageFile(): Result<String> =
      withContext(ioDispatcher) {
         resultOf(block = { createImageFile(extension = JPEG_EXTENSION).absolutePath })
      }


   // Prüft nach der Aufnahme, ob die Kamera eine nicht leere
   // Datei geschrieben hat.
   // Bei Erfolg liefert die Methode deren kanonischen absoluten Pfad.
   override suspend fun confirmCameraImageFile(imagePath: String): Result<String> =
      withContext(ioDispatcher) {
         resultOf(block = {

            // Kanonische Pfade lösen ".." und symbolische Links auf.
            // Die Prüfung verwendet damit den aufgelösten Pfad innerhalb
            // des Bildverzeichnisses.
            val storageDirectory = createStorageDirectory().canonicalFile
            val imageFile = File(imagePath).canonicalFile

            // Der abschließende Pfadtrenner grenzt gleichnamige
            // Nachbarverzeichnisse aus.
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

            // Nach Abbruch oder Kamerafehler kann die vorbereitete
            // Datei leer geblieben sein.
            check(imageFile.length() > 0L) {
               "The camera image is empty: $imagePath"
            }

            imageFile.absolutePath
         })
      }

   // Speichert eine Drawable-Ressource als Bilddatei
   // im privaten App-Verzeichnis.
   override suspend fun saveDrawableToAppStorage(
      drawableResId: Int,
      fileName: String,
      format: ImageFileFormat,
      quality: Int,
   ): Result<String> =
      withContext(ioDispatcher) {
         resultOf(block = {

            // Die Methode akzeptiert für die Bitmap-Kompression
            // nur Qualitätswerte von 0 bis 100.
            require(quality in 0..100) {
               "Image quality must be between 0 and 100."
            }

            // Der Dateiname darf keinen Pfad enthalten.
            // Das gewünschte Bildformat gibt die Endung vor.
            val safeFileName = normalizeFileName(
               fileName = fileName,
               requiredExtension = format.extension,
            )

            // Eine fehlende Drawable-Ressource bricht das Speichern ab.
            val drawable = ContextCompat.getDrawable(
               appContext,
               drawableResId,
            ) ?: error(
               "Drawable resource $drawableResId could not be loaded."
            )

            // Die Komprimierung arbeitet mit einer Bitmap.
            // Andere Drawables werden zunächst gerendert.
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
               // Eine beim Schreiben entstandene Teildatei
               // wird nach Möglichkeit gelöscht.
               targetFile.delete()
               throw throwable
            }
         })
      }

   // Löscht die angegebene Datei. Ohne vorhandene Datei gilt
   // der Vorgang als erfolgreich.
   override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> =
      withContext(ioDispatcher) {
         resultOf(block = {

            // null und leere Pfade bezeichnen keine zu löschende Datei.
            val path = imagePath?.takeUnless(String::isBlank)
               ?: return@resultOf Unit

            val imageFile = File(path)

            // Wurde die Datei bereits entfernt, ist kein
            // weiterer Zugriff nötig.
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
         appContext.filesDir,
         directoryName,
      ).apply {
         check(exists() || mkdirs()) {
            "The image directory could not be created: $absolutePath"
         }
      }

   // Leitet aus einer Content-URI eine geeignete Dateiendung ab.
   private fun determineSourceExtension(sourceUri: Uri): String {

      // Ein bekannter MIME-Typ muss ein Bild bezeichnen.
      val mimeType = appContext.contentResolver.getType(sourceUri)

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

   // Akzeptiert nur einen Dateinamen ohne Verzeichnispfad.
   // Das gewählte Bildformat gibt die endgültige Endung vor.
   private fun normalizeFileName(
      fileName: String,
      requiredExtension: String,
   ): String {

      // File(...).name liefert nur den letzten Teil eines Pfads.
      val safeName = File(fileName).name

      require(safeName.isNotBlank()) {
         "The image file name must not be blank."
      }

      // Unterscheidet sich dieser Teil von der Eingabe,
      // enthielt der Name einen Pfad.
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

      // Für Vektorbilder und andere Drawables dient eine neue
      // Bitmap als Zeichenfläche.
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

      // Diese Endung dient als Fallback, wenn sich das Quellformat
      // nicht bestimmen lässt.
      private const val IMAGE_EXTENSION = ".img"
   }
}

/*
 * Didaktik und Lernziele
 *
 * - Die Schnittstelle IImageFileStorage erlaubt die Wiederverwendung
 *   des Dateizugriffs und den Einsatz eines Fakes im Test.
 *   Der Aufrufer stellt den Dispatcher für I/O bereit.
 * - use schließt InputStream und OutputStream auch bei Fehlern. Beim Fehlschlag
 *   versucht die Implementierung, eine bereits erzeugte Datei zu löschen.
 * - Content-URIs ermöglichen kontrollierten Zugriff aus einer anderen App.
 *   Einen lokalen absoluten Pfad kann die eigene App nach erfolgreicher
 *   Übernahme in Room speichern.
 * - canonicalFile löst symbolische Links und relative Pfadsegmente auf.
 *   Bei der Bestätigung der Kameraaufnahme prüft die Implementierung
 *   anschließend die Verzeichnisgrenze.
 * - MIME-Typ und Dateiendung erfüllen unterschiedliche Aufgaben.
 *   Der ContentResolver liefert nach Möglichkeit die Information
 *   über das Quellformat.
 * - createImageFile(), determineSourceExtension(), drawableToBitmap() und
 *   normalizeFileName() trennen Teilaufgaben der Dateiverwaltung.
 */