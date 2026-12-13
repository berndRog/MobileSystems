package de.rogallab.mobile.shared.data.local.io

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import de.rogallab.mobile.shared.domain.images.IVideoMediaStore
import de.rogallab.mobile.shared.domain.images.PendingVideo
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Schreibt Videos in den gemeinsamen Android-MediaStore.
 *
 * Android 10 und neuer verwenden Scoped Storage mit RELATIVE_PATH und IS_PENDING.
 * Android 9 und älter verwenden die bisherige DATA-Spalte und benötigen
 * WRITE_EXTERNAL_STORAGE zur Laufzeit.
 *
 * Anders als bei ImageMediaStore wird das Video nicht aus einer privaten Datei kopiert.
 * Der Recorder schreibt direkt in den MediaStore-Eintrag und vermeidet so das Speichern
 * großer Videodateien in doppelter Ausführung.
 *
 * @param context Android-Context. Intern wird der Application-Context gehalten.
 * @param ioDispatcher Dispatcher für alle MediaStore- und Dateioperationen.
 */
class VideoMediaStore(
   context: Context,
   private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : IVideoMediaStore {

   // Nur den Application-Context halten, damit keine Activity festgehalten wird.
   // oder einen anderen kurzlebigen UI-Context.
   private val appContext = context.applicationContext

   override suspend fun createPendingVideo(
      groupName: String,
      fileName: String?,
   ): Result<PendingVideo> =
      withContext(ioDispatcher) {

         // Exceptions in Result.failure umwandeln, statt sie direkt offenzulegen.
         storageResult {

            // Das Zielverzeichnis unterhalb von Movies validieren und normalisieren.
            val normalizedGroupName = normalizeGroupName(groupName)

            // Den angeforderten oder einen zeitbasiert erzeugten Namen verwenden.
            val displayName = createDisplayName(fileName)

            // Android 10 führte Scoped Storage und ein anderes
            // Verfahren zur Veröffentlichung gemeinsamer Mediendateien ein.
            val videoUri =
               if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                  insertScopedVideo(normalizedGroupName, displayName)
               else
                  insertLegacyVideo(normalizedGroupName, displayName)

            try {
               // "rw" ist erforderlich: Der MP4-Muxer muss innerhalb der Datei suchen,
               // um den Header nach Abschluss der Aufnahme zu schreiben.
               val descriptor = appContext.contentResolver
                  .openFileDescriptor(videoUri, "rw")
                  ?: error("The MediaStore video could not be opened: $videoUri")

               PendingVideo(
                  uri = videoUri,
                  fileDescriptor = descriptor,
               )
            }
            catch (throwable: Throwable) {
               // Den leeren Eintrag entfernen, wenn er nicht zum Schreiben geöffnet werden kann.
               appContext.contentResolver.delete(videoUri, null, null)
               throw throwable
            }
         }
      }

   override suspend fun publishVideo(videoUri: Uri): Result<Uri> =
      withContext(ioDispatcher) {
         storageResult {

            // Nur Scoped Storage kennt verborgene Einträge. Ältere Einträge sind
            // unmittelbar nach dem Einfügen sichtbar.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

               // Das Video als vollständig markieren, damit es
               // für andere Apps und die Systemgalerie sichtbar wird.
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
         }
      }

   override suspend fun deleteVideoFromMediaStore(videoUri: Uri): Result<Unit> =
      withContext(ioDispatcher) {
         storageResult {

            // Den durch seine Content-Uri identifizierten MediaStore-Eintrag löschen.
            // Der Media-Provider entfernt auch die zugrunde liegende Datei.
            appContext.contentResolver.delete(
               videoUri,
               null,
               null,
            )

            Unit
         }
      }

   // Erzeugt mit Scoped Storage einen verborgenen Videoeintrag auf Android 10 und neuer.
   private fun insertScopedVideo(
      groupName: String,
      displayName: String,
   ): Uri {

      // Die primäre gemeinsame externe Videosammlung verwenden.
      val collection = MediaStore.Video.Media.getContentUri(
         MediaStore.VOLUME_EXTERNAL_PRIMARY,
      )

      // Den neuen MediaStore-Eintrag vor dem Einfügen beschreiben.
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

         // Die Datei während des Schreibens vor anderen Apps verbergen.
         put(
            MediaStore.Video.Media.IS_PENDING,
            1,
         )
      }

      // Einen leeren MediaStore-Eintrag erstellen und seine Content-Uri erhalten.
      return appContext.contentResolver.insert(
         collection,
         contentValues,
      ) ?: error(
         "The MediaStore video could not be created."
      )
   }

   // Erzeugt einen Videoeintrag mit dem älteren gemeinsamen Speichermodell,
   // das Android 9 und älter benötigen.
   @Suppress("DEPRECATION")
   private fun insertLegacyVideo(
      groupName: String,
      displayName: String,
   ): Uri {

      // Das öffentliche Verzeichnis unterhalb des gemeinsamen Movies-Verzeichnisses erstellen.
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

      // Das Überschreiben einer vorhandenen gleichnamigen Datei vermeiden.
      val targetFile = createUniqueTargetFile(
         directory = publicDirectory,
         displayName = displayName,
      )

      // Der ältere MediaStore verwendet den absoluten DATA-Pfad statt RELATIVE_PATH.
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

      // Das ältere Video im MediaStore registrieren.
      return appContext.contentResolver.insert(
         MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
         contentValues,
      ) ?: error(
         "The legacy MediaStore video could not be created."
      )
   }

   // Erstellt den vom MediaStore verwendeten Anzeigenamen.
   // Die Erweiterung ist immer ".mp4", da der Recorder MPEG-4-Dateien schreibt.
   private fun createDisplayName(fileName: String?): String {

      // Den angeforderten Namen verwenden, sofern vorhanden.
      // File(...).name removes possible directory components.
      val requestedName = fileName
         ?.takeUnless(String::isBlank)
         ?.let { requestedFileName ->
            File(requestedFileName).name
         }
         ?: "VID_${timestamp()}"

      // Eine vorhandene Erweiterung vor Anwendung der geforderten entfernen.
      val baseName = requestedName.substringBeforeLast(
         delimiter = '.',
         missingDelimiterValue = requestedName,
      )

      return "$baseName$VIDEO_EXTENSION"
   }

   // Normalisiert und validiert einen Verzeichnisnamen unterhalb des gemeinsamen Movies-Verzeichnisses.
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

   // Zeitbasierter Bestandteil erzeugter Dateinamen.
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
 * - Videos sind groß. Der Weg "erst in eine private Datei aufnehmen, dann in den
 *   MediaStore kopieren" (wie bei ImageMediaStore) würde den Speicherbedarf
 *   verdoppeln. Deshalb schreibt der Recorder hier direkt in den MediaStore-
 *   Eintrag. Die Studierenden sehen, dass die Wahl der Strategie von der
 *   Datengröße abhängt.
 *
 * - IS_PENDING wird hier in seiner eigentlichen Stärke genutzt: Der Eintrag
 *   existiert bereits, ist aber für andere Apps unsichtbar, solange die
 *   Aufnahme läuft. Erst publishVideo() macht ihn sichtbar. Eine halb
 *   geschriebene Aufnahme taucht so nie in der Galerie auf.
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
 * - Fehlerfälle werden aktiv aufgeräumt: Kann der Eintrag nicht geöffnet werden,
 *   wird er sofort gelöscht. Schlägt die Aufnahme fehl, löscht der Aufrufer den
 *   Eintrag. So bleiben keine leeren Videos zurück.
 *
 * - Android 9 und älter kennen weder RELATIVE_PATH noch IS_PENDING. Der
 *   Eintrag ist dort sofort sichtbar, publishVideo() hat in diesem Fall nichts
 *   zu tun. Die Kapselung verbirgt den Unterschied vor den aufrufenden Schichten.
 *
 * - Dependency Inversion: ViewModel und UseCases kennen nur IVideoMediaStore.
 *   Context, ContentResolver, ContentValues und Environment bleiben in der
 *   Data-Schicht. Das ViewModel lässt sich mit einem Fake testen.
 *
 * - Result<T> und storageResult machen Erfolg und Fehler zu einem Teil der
 *   Schnittstelle, wie bei IImageFileStorage und IImageMediaStore.
 */