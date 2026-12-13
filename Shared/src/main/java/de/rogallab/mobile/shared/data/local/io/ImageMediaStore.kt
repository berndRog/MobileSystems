package de.rogallab.mobile.shared.data.local.io

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import de.rogallab.mobile.shared.domain.images.IImageMediaStore
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Exportiert private Bilddateien in den gemeinsamen Android-MediaStore.
 *
 * Android 10 und neuer verwenden Scoped Storage mit RELATIVE_PATH und IS_PENDING.
 * Android 9 und älter verwenden die bisherige DATA-Spalte und benötigen
 * WRITE_EXTERNAL_STORAGE zur Laufzeit.
 *
 * @param context Android-Context. Intern wird der Application-Context gehalten.
 * @param ioDispatcher Dispatcher für alle MediaStore- und Dateioperationen.
 */
class ImageMediaStore(
   context: Context,
   private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : IImageMediaStore {

   // Nur den Application-Context halten, damit keine Activity festgehalten wird.
   // oder einen anderen kurzlebigen UI-Context.
   private val appContext = context.applicationContext

   override suspend fun exportImageToMediaStore(
      imagePath: String,
      groupName: String,
      fileName: String?,
   ): Result<Uri> =
      withContext(ioDispatcher) {

         // Exceptions in Result.failure umwandeln, statt sie direkt offenzulegen.
         storageResult {

            // Die Quelle muss eine vorhandene private Bilddatei sein.
            val sourceFile = File(imagePath)

            check(sourceFile.isFile) {
               "The source image does not exist: $imagePath"
            }

            // Das Zielverzeichnis unterhalb von Pictures validieren und normalisieren.
            val normalizedGroupName = normalizeGroupName(groupName)

            // Den angeforderten Namen oder ersatzweise den Quelldateinamen verwenden.
            val displayName = createDisplayName(
               sourceFile = sourceFile,
               fileName = fileName,
            )

            // MediaStore benötigt einen MIME-Typ, der das exportierte Bild beschreibt.
            val mimeType = determineMimeType(sourceFile)

            // Android 10 führte Scoped Storage und ein anderes
            // Verfahren zur Veröffentlichung gemeinsamer Mediendateien ein.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
               exportScopedImage(
                  sourceFile = sourceFile,
                  groupName = normalizedGroupName,
                  displayName = displayName,
                  mimeType = mimeType,
               )
            else
               exportLegacyImage(
                  sourceFile = sourceFile,
                  groupName = normalizedGroupName,
                  displayName = displayName,
                  mimeType = mimeType,
               )
         }
      }

   override suspend fun deleteImageFromMediaStore(imageUri: Uri): Result<Unit> =
      withContext(ioDispatcher) {
         storageResult {

            // Den durch seine Content-Uri identifizierten MediaStore-Eintrag löschen.
            appContext.contentResolver.delete(
               imageUri,
               null,
               null,
            )

            Unit
         }
      }

   // Exportiert ein Bild mit Scoped Storage auf Android 10 und neuer.
   private fun exportScopedImage(
      sourceFile: File,
      groupName: String,
      displayName: String,
      mimeType: String,
   ): Uri {

      val contentResolver = appContext.contentResolver

      // Die primäre gemeinsame externe Bildsammlung verwenden.
      val collection = MediaStore.Images.Media.getContentUri(
         MediaStore.VOLUME_EXTERNAL_PRIMARY,
      )

      // Den neuen MediaStore-Eintrag vor dem Einfügen beschreiben.
      val contentValues = ContentValues().apply {
         put(
            MediaStore.Images.Media.DISPLAY_NAME,
            displayName,
         )
         put(
            MediaStore.Images.Media.MIME_TYPE,
            mimeType,
         )
         put(
            MediaStore.Images.Media.RELATIVE_PATH,
            "${Environment.DIRECTORY_PICTURES}/$groupName",
         )
         put(
            MediaStore.Images.Media.DATE_TAKEN,
            System.currentTimeMillis(),
         )

         // Die Datei während des Schreibens vor anderen Apps verbergen.
         put(
            MediaStore.Images.Media.IS_PENDING,
            1,
         )
      }

      // Einen leeren MediaStore-Eintrag erstellen und seine Content-Uri erhalten.
      val imageUri = contentResolver.insert(
         collection,
         contentValues,
      ) ?: error(
         "The MediaStore image could not be created."
      )

      try {
         // Die Bytes aus dem privaten App-Speicher in den MediaStore-Eintrag kopieren.
         copyFileToUri(
            sourceFile = sourceFile,
            targetUri = imageUri,
         )

         // Das Bild als vollständig markieren, damit es
         // für andere Apps und die Systemgalerie sichtbar wird.
         val completedValues = ContentValues().apply {
            put(
               MediaStore.Images.Media.IS_PENDING,
               0,
            )
         }

         check(
            contentResolver.update(
               imageUri,
               completedValues,
               null,
               null,
            ) > 0
         ) {
            "The exported MediaStore image could not be published."
         }

         return imageUri
      }
      catch (throwable: Throwable) {
         // Unvollständige MediaStore-Einträge nach fehlgeschlagenem Export entfernen.
         contentResolver.delete(
            imageUri,
            null,
            null,
         )
         throw throwable
      }
   }

   // Exportiert ein Bild mit dem älteren gemeinsamen Speichermodell,
   // das Android 9 und älter benötigen.
   @Suppress("DEPRECATION")
   private fun exportLegacyImage(
      sourceFile: File,
      groupName: String,
      displayName: String,
      mimeType: String,
   ): Uri {

      // Das öffentliche Verzeichnis unterhalb des gemeinsamen Pictures-Verzeichnisses erstellen.
      val publicDirectory = File(
         Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_PICTURES,
         ),
         groupName,
      ).apply {
         check(exists() || mkdirs()) {
            "The public image directory could not be created: $absolutePath"
         }
      }

      // Das Überschreiben einer vorhandenen gleichnamigen Datei vermeiden.
      val targetFile = createUniqueTargetFile(
         directory = publicDirectory,
         displayName = displayName,
      )

      // Der ältere MediaStore verwendet den absoluten DATA-Pfad statt RELATIVE_PATH.
      val contentValues = ContentValues().apply {
         put(
            MediaStore.Images.Media.DISPLAY_NAME,
            targetFile.name,
         )
         put(
            MediaStore.Images.Media.MIME_TYPE,
            mimeType,
         )
         put(
            MediaStore.Images.Media.DATA,
            targetFile.absolutePath,
         )
         put(
            MediaStore.Images.Media.DATE_TAKEN,
            System.currentTimeMillis(),
         )
      }

      val contentResolver = appContext.contentResolver

      // Das ältere Bild im MediaStore registrieren.
      val imageUri = contentResolver.insert(
         MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
         contentValues,
      ) ?: error(
         "The legacy MediaStore image could not be created."
      )

      try {
         // Das Quellbild in das registrierte MediaStore-Ziel kopieren.
         copyFileToUri(
            sourceFile = sourceFile,
            targetUri = imageUri,
         )

         return imageUri
      }
      catch (throwable: Throwable) {
         // Sowohl den MediaStore-Eintrag als auch eine mögliche unvollständige Datei entfernen.
         contentResolver.delete(
            imageUri,
            null,
            null,
         )
         targetFile.delete()
         throw throwable
      }
   }

   // Kopiert eine private Quelldatei in eine Content-Ziel-Uri.
   private fun copyFileToUri(
      sourceFile: File,
      targetUri: Uri,
   ) {

      appContext.contentResolver
         .openOutputStream(
            targetUri,
            "w",
         )
         ?.use { outputStream ->

            // Beide Streams werden nach dem Kopieren automatisch geschlossen.
            sourceFile.inputStream().use { inputStream ->
               inputStream.copyTo(outputStream)
            }
         }
         ?: error(
            "The MediaStore output stream could not be opened: $targetUri"
         )
   }

   // Ermittelt den Bild-MIME-Typ anhand der Dateierweiterung.
   private fun determineMimeType(sourceFile: File): String {

      val extension = sourceFile.extension.lowercase()

      return MimeTypeMap
         .getSingleton()
         .getMimeTypeFromExtension(extension)
         ?.takeIf { mimeType ->
            mimeType.startsWith("image/")
         }
         ?: error(
            "Unsupported image file extension: .${sourceFile.extension}"
         )
   }

   // Erstellt den vom MediaStore verwendeten Anzeigenamen.
   // Die ursprüngliche Dateierweiterung bleibt immer erhalten.
   private fun createDisplayName(
      sourceFile: File,
      fileName: String?,
   ): String {

      // Den angeforderten Namen verwenden, sofern vorhanden.
      // File(...).name removes possible directory components.
      val requestedName = fileName
         ?.takeUnless(String::isBlank)
         ?.let { requestedFileName ->
            File(requestedFileName).name
         }
         ?: sourceFile.name

      // Eine vorhandene Erweiterung vor Anwendung der Quellerweiterung entfernen.
      val baseName = requestedName.substringBeforeLast(
         delimiter = '.',
         missingDelimiterValue = requestedName,
      )

      return "$baseName.${sourceFile.extension.lowercase()}"
   }

   // Normalisiert und validiert einen Verzeichnisnamen unterhalb des gemeinsamen Pictures-Verzeichnisses.
   private fun normalizeGroupName(groupName: String): String {

      // Beide Schrägstrichvarianten unterstützen und leere Pfadsegmente entfernen.
      val pathParts = groupName
         .trim()
         .replace('\\', '/')
         .split('/')
         .filter(String::isNotBlank)

      require(pathParts.isNotEmpty()) {
         "The MediaStore group name must not be blank."
      }

      // Relative Pfadsegmente abweisen, die das vorgesehene Verzeichnis verlassen könnten.
      require(
         pathParts.none { pathPart ->
            pathPart == "." || pathPart == ".."
         }
      ) {
         "The MediaStore group name contains an invalid path segment."
      }

      // Einen normalisierten relativen Pfad neu aufbauen.
      return pathParts.joinToString("/")
   }

   // Findet einen freien Dateinamen, ohne eine vorhandene ältere Datei zu überschreiben.
   private fun createUniqueTargetFile(
      directory: File,
      displayName: String,
   ): File {

      val requestedFile = File(
         directory,
         displayName,
      )

      if (!requestedFile.exists())
         return requestedFile

      val baseName = requestedFile.nameWithoutExtension
      val extension = requestedFile.extension

      var index = 2

      // Ein numerisches Suffix hinzufügen, bis ein unbenutzter Dateiname gefunden wurde.
      while (true) {
         val candidate = File(
            directory,
            "${baseName}_$index.$extension",
         )

         if (!candidate.exists())
            return candidate

         index++
      }
   }
}

/*
 * Didaktik / Lernziele:
 *
 * - Private App-Dateien und gemeinsam sichtbare Mediendateien sind zwei
 *   unterschiedliche Speicherbereiche. ImageFileStorage verwaltet private
 *   Dateien, während ImageMediaStore den bewussten Export in den gemeinsam
 *   genutzten MediaStore übernimmt.
 *
 * - Ein MediaStore-Eintrag wird nicht über einen normalen Dateipfad,
 *   sondern über einen Content-Uri angesprochen.
 *
 * - ContentResolver bildet die zentrale Android-Schnittstelle zum Lesen,
 *   Schreiben, Einfügen, Ändern und Löschen von Content-Uris.
 *
 * - ContentValues beschreibt die Metadaten eines neuen MediaStore-Eintrags,
 *   beispielsweise Dateiname, MIME-Typ, Zielverzeichnis und Aufnahmezeit.
 *
 * - Android 10 führte Scoped Storage ein. Dateien werden seitdem über
 *   RELATIVE_PATH einem öffentlichen Verzeichnis zugeordnet, ohne dass die
 *   Anwendung selbst einen absoluten externen Dateipfad verwalten muss.
 *
 * - IS_PENDING ermöglicht ein zweistufiges Schreiben:
 *   Zunächst wird ein noch unsichtbarer MediaStore-Eintrag erzeugt,
 *   anschließend werden die Bilddaten geschrieben und erst danach wird
 *   die Datei veröffentlicht.
 *
 * - Ältere Android-Versionen verwenden dagegen das Legacy-Storage-Modell
 *   mit einem absoluten Dateipfad in der DATA-Spalte. Der Versionsvergleich
 *   zeigt, wie unterschiedliche Plattform-APIs gekapselt werden können.
 *
 * - MIME-Typ und Dateiendung erfüllen unterschiedliche Aufgaben.
 *   MediaStore benötigt den MIME-Typ, während der Dateiname weiterhin
 *   eine geeignete Dateiendung besitzt.
 *
 * - use sorgt dafür, dass InputStream und OutputStream zuverlässig
 *   geschlossen werden, auch wenn während des Kopierens ein Fehler auftritt.
 *
 * - try/catch wird genutzt, um bei fehlgeschlagenen Exporten bereits
 *   angelegte MediaStore-Einträge wieder zu entfernen. Dadurch bleiben
 *   keine unvollständigen Bilder zurück.
 *
 * - Die Hilfsfunktionen kapseln jeweils eine klar abgegrenzte Aufgabe:
 *   copyFileToUri()        -> Daten kopieren
 *   determineMimeType()    -> MIME-Typ bestimmen
 *   createDisplayName()    -> Dateinamen erzeugen
 *   normalizeGroupName()   -> Zielpfad prüfen
 *   createUniqueTargetFile() -> Namenskollisionen vermeiden
 *
 * - Die Trennung zwischen IImageMediaStore und ImageMediaStore zeigt erneut
 *   das Dependency-Inversion-Prinzip: Höhere Schichten hängen von einer
 *   Schnittstelle ab, während Android-spezifische Details in der konkreten
 *   Implementierung verbleiben.
 */
