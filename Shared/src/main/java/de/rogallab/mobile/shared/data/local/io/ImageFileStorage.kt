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
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speichert Bilder in einem konfigurierbaren Unterverzeichnis des privaten App-Dateibereichs.
 *
 * Die Klasse kapselt Android-spezifischen Dateizugriff und implementiert den
 * plattformunabhängigen IImageFileStorage-Schnittstelle der höheren Schichten.
 *
 * @param context Android-Context. Intern wird der Application-Context gehalten.
 * @param directoryName Subdirectory below Context.filesDir.
 * @param ioDispatcher Dispatcher für alle Dateioperationen.
 * @param fileProviderAuthority In der FileProvider-Deklaration der Bibliothek angegebene Authority.
 */
class ImageFileStorage(
   context: Context,
   private val directoryName: String,
   private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
   private val fileProviderAuthority: String = "${context.packageName}.fileprovider",
) : IImageFileStorage {

   // Nur den Application-Context halten, damit keine Activity oder anderer UI-Context zurückgehalten wird.
   private val appContext = context.applicationContext

   // Kopiert ein Bild aus einer lesbaren Content-Uri in den privaten App-Speicher.
   // Die Uri kann vom Photo Picker, MediaStore, einem anderen
   // ContentProvider oder FileProvider stammen.
   override suspend fun copyImageToAppStorage(
      sourceUri: Uri
   ): Result<String> =
      withContext(ioDispatcher) {

         // Exceptions in Result.failure umwandeln, statt sie direkt offenzulegen.
         storageResult {

            // Die Zieldatei vor dem Kopieren des Quellinhalts erstellen.
            val targetFile = createImageFile(
               extension = determineSourceExtension(sourceUri),
            )

            try {
               // Die Content-Uri öffnen und ihre Bytes in den privaten App-Speicher kopieren.
               appContext.contentResolver
                  .openInputStream(sourceUri)
                  ?.use { inputStream ->
                     targetFile.outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                     }
                  }
                  ?: error("The selected image could not be opened: $sourceUri")

               // Eine erfolgreiche Kopie muss eine nicht leere Datei erzeugen.
               check(targetFile.length() > 0L) {
                  "The copied image file is empty: ${targetFile.absolutePath}"
               }

               // Room kann diesen absoluten Pfad ohne dauerhaft gehaltene Uri-Berechtigungen speichern.
               targetFile.absolutePath
            }
            catch (throwable: Throwable) {
               // Unvollständige Dateien nach fehlgeschlagenem Kopieren entfernen.
               targetFile.delete()
               throw throwable
            }
         }
      }

   // Erzeugt eine leere private JPEG-Datei und ihre FileProvider-Uri für TakePicture.
   override suspend fun createCameraImageFile(): Result<CameraImageFile> =
      withContext(ioDispatcher) {
         storageResult {

            // Eine leere JPEG-Datei erstellen, die von der Kamera-App gefüllt wird.
            val imageFile = createImageFile(
               extension = JPEG_EXTENSION,
            )

            try {
               // Die private Datei in eine Content-Uri umwandeln, die sicher
               // vorübergehend an eine externe Kamera-App weitergegeben werden kann.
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
               // Die vorläufige Datei entfernen, wenn die Uri nicht erzeugt werden kann.
               imageFile.delete()
               throw throwable
            }
         }
      }

   // Erzeugt eine leere private JPEG-Datei, etwa als Ziel für CameraX ImageCapture.
   override suspend fun createPrivateImageFile(): Result<String> =
      withContext(ioDispatcher) {
         storageResult { createImageFile(extension = JPEG_EXTENSION).absolutePath }
      }


   // Prüft, ob eine Kamera-App eine nicht leere private Bilddatei geschrieben hat.
   // Der geprüfte absolute Pfad wird unverändert zurückgegeben.
   override suspend fun confirmCameraImageFile(imagePath: String): Result<String> =
      withContext(ioDispatcher) {
         storageResult {

            // Kanonische Pfade auflösen, damit keine Pfade außerhalb
            // des konfigurierten Bildverzeichnisses über ".." oder symbolische Links akzeptiert werden.
            val storageDirectory = createStorageDirectory().canonicalFile
            val imageFile = File(imagePath).canonicalFile

            // Nur Dateien innerhalb dieses Speicherverzeichnisses akzeptieren.
            check(
               imageFile.path.startsWith(
                  "${storageDirectory.path}${File.separator}",
               )
            ) {
               "The camera image is outside the configured storage directory."
            }

            // Prüfen, dass die Kamera-App tatsächlich eine Datei erzeugt hat.
            check(imageFile.isFile) {
               "The camera image does not exist: $imagePath"
            }

            // Eine abgebrochene oder fehlgeschlagene Kameraoperation kann eine leere Datei hinterlassen.
            check(imageFile.length() > 0L) {
               "The camera image is empty: $imagePath"
            }

            imageFile.absolutePath
         }
      }

   // Schreibt eine Drawable-Ressource in den privaten App-Speicher
   override suspend fun saveDrawableToAppStorage(
      drawableResId: Int,
      fileName: String,
      format: ImageFileFormat,
      quality: Int,
   ): Result<String> =
      withContext(ioDispatcher) {
         storageResult {

            // Bitmap-Komprimierung akzeptiert Qualitätswerte zwischen 0 und 100.
            require(quality in 0..100) {
               "Image quality must be between 0 and 100."
            }

            // Pfadbestandteile entfernen und die vom Format geforderte Erweiterung erzwingen.
            val safeFileName = normalizeFileName(
               fileName = fileName,
               requiredExtension = format.extension,
            )

            // Das Drawable aus Android-Ressourcen laden.
            val drawable = ContextCompat.getDrawable(
               appContext,
               drawableResId,
            ) ?: error(
               "Drawable resource $drawableResId could not be loaded."
            )

            // Drawables müssen vor der Komprimierung in eine Bitmap umgewandelt werden.
            val bitmap = drawableToBitmap(drawable)

            val targetFile = File(
               createStorageDirectory(),
               safeFileName,
            )

            try {
               // Die Bitmap im angeforderten Bildformat kodieren.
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
               // Teilweise geschriebene Bilddateien nicht behalten.
               targetFile.delete()
               throw throwable
            }
         }
      }

   // Löscht ein privates Bild. null, ein leerer oder ein fehlender Pfad gelten als Erfolg.
   override suspend fun deleteImageFromAppStorage(imagePath: String?): Result<Unit> =
      withContext(ioDispatcher) {
         storageResult {

            // null und leere Pfade bedeuten, dass nichts zu löschen ist.
            val path = imagePath?.takeUnless(String::isBlank)
               ?: return@storageResult Unit

            val imageFile = File(path)

            // Das Löschen einer fehlenden Datei gilt als Erfolg.
            check(!imageFile.exists() || imageFile.delete()) {
               "The image file could not be deleted: $path"
            }
         }
      }

   // Erzeugt eine eindeutig benannte leere Bilddatei im privaten Bildverzeichnis.
   private fun createImageFile(extension: String): File =
      File(
         createStorageDirectory(),
         "${UUID.randomUUID()}$extension",
      ).apply {
         check(createNewFile()) {
            "The image file could not be created: $absolutePath"
         }
      }

   // Liefert das konfigurierte private Bildverzeichnis und erstellt es bei Bedarf.
   private fun createStorageDirectory(): File =
      File(
         appContext.filesDir,
         directoryName,
      ).apply {
         check(exists() || mkdirs()) {
            "The image directory could not be created: $absolutePath"
         }
      }

   // Ermittelt eine geeignete Dateierweiterung für über eine Content-Uri ausgewählte Inhalte.
   private fun determineSourceExtension(sourceUri: Uri): String {

      // Den vom ContentResolver bereitgestellten MIME-Typ bevorzugen.
      val mimeType = appContext.contentResolver.getType(sourceUri)

      if (mimeType != null)
         require(mimeType.startsWith("image/")) {
            "The selected content is not an image: $mimeType"
         }

      // Den MIME-Typ in eine übliche Dateierweiterung umwandeln.
      val mimeExtension = mimeType
         ?.let { imageMimeType ->
            MimeTypeMap
               .getSingleton()
               .getExtensionFromMimeType(imageMimeType)
         }
         ?.normalizeExtension()

      if (mimeExtension != null)
         return mimeExtension

      // Fehlt eine MIME-Erweiterung, versuchen, eine aus dem Uri-Pfad abzuleiten.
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

      // Einen neutralen Fallback verwenden, wenn weder MIME-Typ noch Pfad das Format erkennen lassen.
      return pathExtension ?: IMAGE_EXTENSION
   }

   // Verhindert die Übergabe von Verzeichnispfaden und verwendet
   // die vom gewählten Bildformat geforderte Erweiterung.
   private fun normalizeFileName(
      fileName: String,
      requiredExtension: String,
   ): String {

      // File(...).name erhält nur den letzten Dateinamenbestandteil.
      val safeName = File(fileName).name

      require(safeName.isNotBlank()) {
         "The image file name must not be blank."
      }

      // Dateinamen mit Pfadbestandteilen abweisen, statt sie stillschweigend anzunehmen.
      require(safeName == fileName) {
         "The image file name must not contain a path."
      }

      // Eine vorhandene Erweiterung vor dem Anhängen der geforderten entfernen.
      val baseName = safeName.substringBeforeLast(
         '.',
         missingDelimiterValue = safeName,
      )

      return "$baseName$requiredExtension"
   }

   // Wandelt jedes Drawable in eine Bitmap um, die in eine Bilddatei geschrieben werden kann.
   private fun drawableToBitmap(drawable: Drawable): Bitmap {

      // Eine vorhandene Bitmap wiederverwenden, wenn das Drawable bereits eine enthält.
      if (drawable is BitmapDrawable && drawable.bitmap != null)
         return drawable.bitmap

      // Vektor- und andere Drawables werden auf eine neue Bitmap gerendert.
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

   // Ordnet das Domain-Bildformat dem Android-Bitmap-Komprimierungsformat zu.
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

   // Wandelt Erweiterungen in Kleinbuchstaben um und verwendet für JPEG-Dateien einheitlich ".jpg".
   private fun String.normalizeExtension(): String {
      val normalized = lowercase()

      return when (normalized) {
         "jpeg" -> JPEG_EXTENSION
         else -> ".$normalized"
      }
   }

   companion object {
      private const val JPEG_EXTENSION = ".jpg"

      // Wird nur verwendet, wenn sich das tatsächliche Quellformat nicht bestimmen lässt.
      private const val IMAGE_EXTENSION = ".img"
   }
}

/*
 * Didaktik / Lernziele:
 *
 * - Die Schnittstelle IImageFileStorage trennt die fachlich benötigten
 *   Dateioperationen von ihrer Android-spezifischen Implementierung.
 *
 * - Android-Komponenten wie Context, ContentResolver, FileProvider,
 *   Drawable und Bitmap bleiben dadurch in der Data-/Infrastructure-Schicht.
 *
 * - Dateioperationen sind blockierende I/O-Operationen und werden deshalb
 *   mit withContext(ioDispatcher) außerhalb des Main Threads ausgeführt.
 *
 * - Result<T> macht Erfolg und Fehler zu einem expliziten Bestandteil der
 *   Schnittstelle. Aufrufer müssen technische Exceptions dadurch nicht
 *   unmittelbar behandeln.
 *
 * - use schließt Streams automatisch und demonstriert den sicheren Umgang
 *   mit Ressourcen.
 *
 * - try/catch wird zusätzlich genutzt, um bei Fehlern bereits erzeugte oder
 *   teilweise beschriebene Dateien wieder zu entfernen.
 *
 * - Content-Uris und Dateipfade erfüllen unterschiedliche Aufgaben:
 *   Ein Content-Uri wird zum kontrollierten Austausch mit anderen Android-Apps
 *   verwendet, während der absolute Pfad für private App-Dateien gespeichert
 *   werden kann.
 *
 * - FileProvider ermöglicht es, einer Kamera-App temporär Zugriff auf eine
 *   private Datei zu geben, ohne einen file://-Uri offenzulegen.
 *
 * - canonicalFile und die Prüfung des Speicherverzeichnisses zeigen, dass
 *   Dateipfade vor ihrer Verwendung validiert werden sollten.
 *
 * - MIME-Typ und Dateiendung sind nicht identisch. Wenn möglich wird deshalb
 *   zuerst der vom ContentResolver gelieferte MIME-Typ ausgewertet.
 *
 * - Helper-Funktionen wie createImageFile(), determineSourceExtension(),
 *   drawableToBitmap() und normalizeFileName() zerlegen eine umfangreichere
 *   Infrastrukturaufgabe in kleine, klar abgegrenzte Operationen.
 *
 * - Die Implementierung demonstriert außerdem Dependency Injection:
 *   Context, directoryName und CoroutineDispatcher werden von außen
 *   bereitgestellt und nicht innerhalb der Klasse erzeugt.
 */