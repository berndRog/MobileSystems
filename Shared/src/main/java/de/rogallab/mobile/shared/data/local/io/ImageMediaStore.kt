package de.rogallab.mobile.shared.data.local.io

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import de.rogallab.mobile.shared.domain.images.IImageMediaStore
import de.rogallab.mobile.shared.domain.utilities.resultOf
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Exportiert private Bilddateien in den gemeinsam genutzten Android-MediaStore.
 *
 * Ab Android 10 nutzt Scoped Storage die Angaben RELATIVE_PATH und IS_PENDING.
 * Bis Android 9 schreibt die App den absoluten Dateipfad in die Spalte DATA.
 * Dafür benötigt sie zur Laufzeit WRITE_EXTERNAL_STORAGE.
 *
 * @param context Android-Context. Die Klasse hält nur den Application Context.
 * @param _ioDispatcher Dispatcher für MediaStore- und Dateioperationen.
 */
class ImageMediaStore(
   context: Context,
   private val _ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : IImageMediaStore {

   // Der Application Context überdauert einzelne Activities.
   // So speichert der Dienst keine Referenz auf deren UI-Context.
   private val _appContext = context.applicationContext

   override suspend fun exportImageToMediaStore(
      imagePath: String,
      groupName: String,
      fileName: String?,
   ): Result<Uri> =
      withContext(_ioDispatcher) {

         // Datei- und Provider-Fehler gehen als Result an den Aufrufer.
         resultOf(block = {

            // Die Quelle muss als Datei vorliegen,
            // bevor ein MediaStore-Eintrag entsteht.
            val sourceFile = File(imagePath)

            check(sourceFile.isFile) {
               "The source image does not exist: $imagePath"
            }

            // Der Gruppenname bildet einen geprüften relativen
            // Pfad unter Pictures.
            val normalizedGroupName = normalizeGroupName(groupName)

            // Ohne eigenen Namen übernimmt der Export den Namen der Quelldatei.
            val displayName = createDisplayName(
               sourceFile = sourceFile,
               fileName = fileName,
            )

            // Der MIME-Typ beschreibt das Bildformat für den MediaStore.
            val mimeType = determineMimeType(sourceFile)

            // Ab Android 10 verwaltet der MediaStore den Zielpfad.
            // Auf älteren Geräten legt die App den öffentlichen
            // Pfad selbst fest.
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
         })
      }

   override suspend fun deleteImageFromMediaStore(imageUri: Uri): Result<Unit> =
      withContext(_ioDispatcher) {
         resultOf(block = {

            // Die Content-URI identifiziert den zu löschenden
            // MediaStore-Eintrag.
            _appContext.contentResolver.delete(
               imageUri,
               null,
               null,
            )

            Unit
         })
      }

   // Exportiert ein Bild mit Scoped Storage ab Android 10.
   private fun exportScopedImage(
      sourceFile: File,
      groupName: String,
      displayName: String,
      mimeType: String,
   ): Uri {

      val contentResolver = _appContext.contentResolver

      // Der Eintrag gehört zur Bildsammlung des primären gemeinsamen Speichers.
      val collection = MediaStore.Images.Media.getContentUri(
         MediaStore.VOLUME_EXTERNAL_PRIMARY,
      )

      // Die Metadaten geben dem MediaStore Name, Format,
      // Zielverzeichnis und Aufnahmezeit vor.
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

         // Solange IS_PENDING gesetzt ist, bleibt der Eintrag
         // für andere Apps verborgen.
         put(
            MediaStore.Images.Media.IS_PENDING,
            1,
         )
      }

      // Beim Anlegen liefert der MediaStore die URI für den Schreibzugriff.
      val imageUri = contentResolver.insert(
         collection,
         contentValues,
      ) ?: error(
         "The MediaStore image could not be created."
      )

      try {
         // Der Inhalt der privaten Datei wird über die URI
         // in den neuen Eintrag kopiert.
         copyFileToUri(
            sourceFile = sourceFile,
            targetUri = imageUri,
         )

         // Nach dem Kopieren wird IS_PENDING zurückgesetzt.
         // Erst dann können Galerie und andere Apps das Bild sehen.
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
         // Scheitert der Export, versucht die App den unvollständigen
         // Eintrag zu löschen.
         contentResolver.delete(
            imageUri,
            null,
            null,
         )
         throw throwable
      }
   }

   // Exportiert ein Bild in den öffentlichen Speicher bis Android 9.
   // Für diese Variante berechnet die App einen absoluten Zielpfad.
   @Suppress("DEPRECATION")
   private fun exportLegacyImage(
      sourceFile: File,
      groupName: String,
      displayName: String,
      mimeType: String,
   ): Uri {

      // Die Gruppe bildet ein Unterverzeichnis des öffentlichen
      // Pictures-Verzeichnisses.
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

      // Ein freier Dateiname schützt bereits vorhandene Bilder beim Export.
      val targetFile = createUniqueTargetFile(
         directory = publicDirectory,
         displayName = displayName,
      )

      // Das ältere MediaStore-Modell bekommt den absoluten Pfad über DATA.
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

      val contentResolver = _appContext.contentResolver

      // Die Registrierung verknüpft den Dateipfad mit einer Content-URI.
      val imageUri = contentResolver.insert(
         MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
         contentValues,
      ) ?: error(
         "The legacy MediaStore image could not be created."
      )

      try {
         // Der Export schreibt das Bild in den registrierten Eintrag.
         copyFileToUri(
            sourceFile = sourceFile,
            targetUri = imageUri,
         )

         return imageUri
      }
      catch (throwable: Throwable) {
         // Nach einem Fehler versucht die App, den Eintrag und eine mögliche
         // Teildatei zu löschen.
         contentResolver.delete(
            imageUri,
            null,
            null,
         )
         targetFile.delete()
         throw throwable
      }
   }

   // Kopiert eine Quelldatei über eine Content-URI in den MediaStore.
   private fun copyFileToUri(
      sourceFile: File,
      targetUri: Uri,
   ) {

      _appContext.contentResolver
         .openOutputStream(
            targetUri,
            "w",
         )
         ?.use { outputStream ->

            // use schließt beide Streams auch dann,
            // wenn das Kopieren fehlschlägt.
            sourceFile.inputStream().use { inputStream ->
               inputStream.copyTo(outputStream)
            }
         }
         ?: error(
            "The MediaStore output stream could not be opened: $targetUri"
         )
   }

   // Ermittelt aus der Dateiendung einen MIME-Typ und prüft,
   // ob er ein Bild bezeichnet.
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

   // Bestimmt den sichtbaren Dateinamen im MediaStore.
   // Die Dateiendung stammt immer aus der Quelle und wird kleingeschrieben.
   private fun createDisplayName(
      sourceFile: File,
      fileName: String?,
   ): String {

      // Ein übergebener nicht leerer Name hat Vorrang.
      // File(...).name entfernt Verzeichnisbestandteile aus diesem Namen.
      val requestedName = fileName
         ?.takeUnless(String::isBlank)
         ?.let { requestedFileName ->
            File(requestedFileName).name
         }
         ?: sourceFile.name

      // Die Endung der Quelle ersetzt eine Endung im gewählten Namen.
      val baseName = requestedName.substringBeforeLast(
         delimiter = '.',
         missingDelimiterValue = requestedName,
      )

      return "$baseName.${sourceFile.extension.lowercase()}"
   }

   // Prüft einen relativen Gruppenpfad unter dem öffentlichen
   // Pictures-Verzeichnis.
   private fun normalizeGroupName(groupName: String): String {

      // Vereinheitlicht Schrägstriche und überspringt leere Pfadsegmente.
      val pathParts = groupName
         .trim()
         .replace('\\', '/')
         .split('/')
         .filter(String::isNotBlank)

      require(pathParts.isNotEmpty()) {
         "The MediaStore group name must not be blank."
      }

      // Die Segmente "." und ".." sind im Gruppenpfad unzulässig.
      require(
         pathParts.none { pathPart ->
            pathPart == "." || pathPart == ".."
         }
      ) {
         "The MediaStore group name contains an invalid path segment."
      }

      // Der MediaStore erhält die geprüften Segmente mit einheitlichen
      // Schrägstrichen.
      return pathParts.joinToString("/")
   }

   // Sucht einen freien Dateinamen für den Export auf älteren Geräten.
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

      // Bei einer Namenskollision erhalten die Kandidaten
      // eine fortlaufende Nummer.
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
 * Didaktik
 * ImageFileStorage verwaltet private Dateien. ImageMediaStore kopiert ein
 * Bild bewusst in den gemeinsamen Medienspeicher.
 *
 * Der ContentResolver greift über Content-URIs auf Einträge zu. Beim Anlegen
 * beschreiben ContentValues Dateiname, MIME-Typ und Zielordner.
 *
 * Mit Scoped Storage legt die App zuerst einen verborgenen Eintrag an. Sie
 * schreibt die Daten und nimmt IS_PENDING erst nach dem Kopieren zurück.
 * Ältere Geräte nutzen DATA mit einem absoluten Pfad. In beiden Fällen
 * bekommt der Aufrufer eine Content-URI.
 *
 * Scheitert das Kopieren, versucht die Implementierung, den Eintrag und eine
 * halbe Datei zu entfernen. Auch das kann scheitern.
 *
 * Jede Hilfsfunktion hat eine Aufgabe:
 *
 *    copyFileToUri()          -> Daten kopieren
 *    determineMimeType()      -> MIME-Typ bestimmen
 *    createDisplayName()      -> Dateinamen erzeugen
 *    normalizeGroupName()     -> Zielpfad prüfen
 *    createUniqueTargetFile() -> doppelte Namen vermeiden
 *
 * Lernziele
 * - Sie können ein Bild über den MediaStore veröffentlichen.
 * - Sie können erklären, wozu IS_PENDING dient.
 */
