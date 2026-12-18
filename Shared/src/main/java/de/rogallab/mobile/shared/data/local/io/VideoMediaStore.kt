package de.rogallab.mobile.shared.data.local.io

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.images.PendingVideo
import de.rogallab.mobile.shared.domain.utilities.resultOf
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Schreibt Videos in den gemeinsam genutzten Android-MediaStore.
 *
 * Ab Android 10 nutzt Scoped Storage die Angaben RELATIVE_PATH und IS_PENDING.
 * Bis Android 9 schreibt die App den absoluten Dateipfad in die Spalte DATA.
 * Dafür benötigt sie zur Laufzeit WRITE_EXTERNAL_STORAGE.
 *
 * Anders als beim Bildexport gibt es hier keine private Quelldatei.
 * Der Recorder schreibt direkt in den MediaStore-Eintrag.
 * Dadurch muss die App große Videos nicht doppelt speichern.
 *
 * @param context Android-Context. Die Klasse hält nur den Application Context.
 * @param ioDispatcher Dispatcher für MediaStore- und Dateioperationen.
 */
class VideoMediaStore(
   context: Context,
   private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : IVideoMediaStore {

   // Der Application Context überdauert einzelne Activities.
   // So speichert der Dienst keine Referenz auf deren UI-Context.
   private val appContext = context.applicationContext

   override suspend fun createPendingVideo(
      groupName: String,
      fileName: String?,
   ): Result<PendingVideo> =
      withContext(ioDispatcher) {

         // Datei- und Provider-Fehler gehen als Result an den Aufrufer.
         resultOf(block = {

            // Der Gruppenname bildet einen geprüften relativen
            // Pfad unter Movies.
            val normalizedGroupName = normalizeGroupName(groupName)

            // Ohne eigenen Namen erhält die Aufnahme
            // einen Dateinamen mit Zeitstempel.
            val displayName = createDisplayName(fileName)

            // Ab Android 10 verwaltet der MediaStore den Zielpfad.
            // Auf älteren Geräten legt die App den öffentlichen
            // Pfad selbst fest.
            val videoUri =
               if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                  insertScopedVideo(normalizedGroupName, displayName)
               else
                  insertLegacyVideo(normalizedGroupName, displayName)

            try {
               // Der MP4-Muxer braucht den Modus "rw",
               // damit er Dateipositionen ändern kann.
               // Beim Abschluss der Aufnahme springt er zum Header zurück.
               val descriptor = appContext.contentResolver
                  .openFileDescriptor(videoUri, "rw")
                  ?: error("The MediaStore video could not be opened: $videoUri")

               PendingVideo(
                  uri = videoUri,
                  fileDescriptor = descriptor,
               )
            }
            catch (throwable: Throwable) {
               // Schlägt das Öffnen fehl, versucht die App den leeren
               // Eintrag zu löschen.
               appContext.contentResolver.delete(videoUri, null, null)
               throw throwable
            }
         })
      }

   override suspend fun publishVideo(videoUri: Uri): Result<Uri> =
      withContext(ioDispatcher) {
         resultOf(block = {

            // Nur Scoped Storage unterstützt noch unveröffentlichte Einträge.
            // Auf älteren Geräten ist der Eintrag
            // bereits nach dem Anlegen sichtbar.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

               // Beim Veröffentlichen setzt die App IS_PENDING zurück.
               // Damit steht das fertige Video auch Galerie und anderen
               // Apps zur Verfügung.
               val completedValues = ContentValues().apply {
                  put(
                     MediaStore.Video.Media.IS_PENDING,
                     0,
                  )
               }

               check(
                  appContext.contentResolver.update(
                     videoUri,
                     completedValues,
                     null,
                     null,
                  ) > 0
               ) {
                  "The MediaStore video could not be published."
               }
            }

            videoUri
         })
      }

   override suspend fun deleteVideoFromMediaStore(videoUri: Uri): Result<Unit> =
      withContext(ioDispatcher) {
         resultOf(block = {

            // Die Content-URI bezeichnet den MediaStore-Eintrag.
            // Eine fehlende Zeile ist zulässig. Der Rückgabewert von delete
            // wird deshalb nicht geprüft.
            appContext.contentResolver.delete(
               videoUri,
               null,
               null,
            )

            Unit
         })
      }

   // Legt ab Android 10 einen zunächst unveröffentlichten Videoeintrag an.
   private fun insertScopedVideo(
      groupName: String,
      displayName: String,
   ): Uri {

      // Der Eintrag gehört zur Videosammlung des primären
      // gemeinsamen Speichers.
      val collection = MediaStore.Video.Media.getContentUri(
         MediaStore.VOLUME_EXTERNAL_PRIMARY,
      )

      // Die Metadaten geben dem MediaStore Name, Format,
      // Zielverzeichnis und Aufnahmezeit vor.
      val contentValues = ContentValues().apply {
         put(
            MediaStore.Video.Media.DISPLAY_NAME,
            displayName,
         )
         put(
            MediaStore.Video.Media.MIME_TYPE,
            VIDEO_MIME_TYPE,
         )
         put(
            MediaStore.Video.Media.RELATIVE_PATH,
            "${Environment.DIRECTORY_MOVIES}/$groupName",
         )
         put(
            MediaStore.Video.Media.DATE_TAKEN,
            System.currentTimeMillis(),
         )

         // Solange IS_PENDING gesetzt ist, bleibt der Eintrag
         // für andere Apps verborgen.
         put(
            MediaStore.Video.Media.IS_PENDING,
            1,
         )
      }

      // Beim Anlegen liefert der MediaStore die URI für den Schreibzugriff.
      return appContext.contentResolver.insert(
         collection,
         contentValues,
      ) ?: error(
         "The MediaStore video could not be created."
      )
   }

   // Legt auf Geräten bis Android 9 einen öffentlichen Videoeintrag an.
   // Für diese Variante berechnet die App einen absoluten Zielpfad.
   @Suppress("DEPRECATION")
   private fun insertLegacyVideo(
      groupName: String,
      displayName: String,
   ): Uri {

      // Die Gruppe bildet ein Unterverzeichnis des öffentlichen
      // Movies-Verzeichnisses.
      val publicDirectory = File(
         Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_MOVIES,
         ),
         groupName,
      ).apply {
         check(exists() || mkdirs()) {
            "The public video directory could not be created: $absolutePath"
         }
      }

      // Ein freier Dateiname schützt bereits vorhandene Videos.
      val targetFile = createUniqueTargetFile(
         directory = publicDirectory,
         displayName = displayName,
      )

      // Das ältere MediaStore-Modell bekommt den absoluten Pfad über DATA.
      val contentValues = ContentValues().apply {
         put(
            MediaStore.Video.Media.DISPLAY_NAME,
            targetFile.name,
         )
         put(
            MediaStore.Video.Media.MIME_TYPE,
            VIDEO_MIME_TYPE,
         )
         put(
            MediaStore.Video.Media.DATA,
            targetFile.absolutePath,
         )
         put(
            MediaStore.Video.Media.DATE_TAKEN,
            System.currentTimeMillis(),
         )
      }

      // Die Registrierung verknüpft den Dateipfad mit einer Content-URI.
      return appContext.contentResolver.insert(
         MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
         contentValues,
      ) ?: error(
         "The legacy MediaStore video could not be created."
      )
   }

   // Bestimmt den sichtbaren Dateinamen im MediaStore.
   // Die Endung ist stets ".mp4", weil der Recorder MPEG-4 schreibt.
   private fun createDisplayName(fileName: String?): String {

      // Ein übergebener nicht leerer Name hat Vorrang.
      // File(...).name entfernt Verzeichnisbestandteile aus diesem Namen.
      val requestedName = fileName
         ?.takeUnless(String::isBlank)
         ?.let { requestedFileName ->
            File(requestedFileName).name
         }
         ?: "VID_${timestamp()}"

      // Die festgelegte Videoendung ersetzt eine Endung im gewählten Namen.
      val baseName = requestedName.substringBeforeLast(
         delimiter = '.',
         missingDelimiterValue = requestedName,
      )

      return "$baseName$VIDEO_EXTENSION"
   }

   // Prüft einen relativen Gruppenpfad unter dem öffentlichen
   // Movies-Verzeichnis.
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

   // Sucht einen freien Dateinamen für die Aufnahme auf älteren Geräten.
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

   // Erzeugt den Zeitstempel für automatisch vergebene Dateinamen.
   private fun timestamp(): String =
      SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US)
         .format(System.currentTimeMillis())

   companion object {
      private const val VIDEO_MIME_TYPE = "video/mp4"
      private const val VIDEO_EXTENSION = ".mp4"
   }
}

/*
 * Didaktik / Lernziele:
 *
 * - Videos sind groß. Der Weg "erst in eine private Datei aufnehmen,
 *   dann in den MediaStore kopieren" (wie bei ImageMediaStore) würde
 *   den Speicherbedarf verdoppeln. Deshalb schreibt der Recorder
 *   hier direkt in den MediaStore- Eintrag. Die Studierenden sehen,
 *   dass die Wahl der Strategie von der Datengröße abhängt.
 *
 * - Ab Android 10 bleibt der Eintrag während der Aufnahme für andere Apps
 *   verborgen, solange IS_PENDING gesetzt ist. publishVideo() setzt dieses
 *   Flag nach erfolgreicher Aufnahme zurück. So erscheint das Video erst
 *   nach der Veröffentlichung in der Galerie.
 *
 * - Das Schreiben ist ein Vorgang in drei Schritten, die an unterschiedlichen
 *   Stellen passieren:
 *   createPendingVideo()      -> Eintrag anlegen und Descriptor öffnen
 *   Aufnahme (CameraX)        -> Daten schreiben
 *   publishVideo() / delete   -> veröffentlichen oder verwerfen
 *   Der Zustand dazwischen wird in PendingVideo gehalten.
 *
 * - ParcelFileDescriptor ist das Android-Gegenstück zu einem geöffneten
 *   Dateihandle. Er entkoppelt die Domain von CameraX: Die Schnittstelle
 *   kennt weder MediaStoreOutputOptions noch andere CameraX-Typen. Jede
 *   Bibliothek, die in einen Descriptor schreiben kann, ist einsetzbar.
 *
 * - Der Modus "rw" ist nötig, weil der MP4-Container beim Beenden der Aufnahme
 *   zurückspringt und den Header schreibt. Ein nur schreibbarer, nicht
 *   suchbarer Datenstrom reicht dafür nicht aus.
 *
 * - PendingVideo implementiert Closeable. Das Schließen des Descriptors gehört
 *   zu dem, der ihn benutzt, und geschieht erst nach dem Finalize-Ereignis der
 *   Aufnahme.
 *
 * - Lässt sich der Eintrag nicht zum Schreiben öffnen, versucht die Klasse,
 *   ihn sofort zu löschen. Scheitert erst die Aufnahme, veranlasst der
 *   Aufrufer das Löschen des Eintrags.
 *
 * - Android 9 und älter kennen weder RELATIVE_PATH noch IS_PENDING. Der Eintrag
 *   ist dort sofort sichtbar, publishVideo() hat in diesem Fall nichts zu tun.
 *   Die Kapselung verbirgt den Unterschied vor den aufrufenden Schichten.
 *
 * - Dependency Inversion: ViewModel und UseCases kennen nur IVideoMediaStore.
 *   Context, ContentResolver, ContentValues und Environment bleiben in der
 *   Data-Schicht. Das ViewModel lässt sich mit einem Fake testen.
 *
 * - Result<T> und resultOf machen Erfolg und Fehler zu einem Teil der
 *   Schnittstelle, wie bei IImageFileStorage und IImageMediaStore.
 */