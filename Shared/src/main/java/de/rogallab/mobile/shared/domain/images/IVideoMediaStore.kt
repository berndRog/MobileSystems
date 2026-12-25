package de.rogallab.mobile.shared.domain.images

import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.Closeable
import java.io.IOException

/**
 * Hält den geöffneten Dateideskriptor für einen vorbereiteten
 * MediaStore-Videoeintrag. Der Aufrufer schließt PendingVideo,
 * wenn die Aufnahme den Deskriptor nicht mehr benötigt.
 *
 * @property uri Content-URI für die anschließende
 *    Veröffentlichung oder Löschung.
 * @property fileDescriptor Schreibbarer Dateideskriptor, der Änderungen
 *    der Dateiposition erlaubt.
 */
class PendingVideo(
   val uri: Uri,
   val fileDescriptor: ParcelFileDescriptor,
) : Closeable {

   override fun close() {
      // Die Aufnahme kann den Deskriptor bereits geschlossen haben.
      try {
         fileDescriptor.close()
      }
      catch (exception: IOException) {
      }
   }
}

/**
 * Stellt Videooperationen für den gemeinsam genutzten
 * Android-MediaStore bereit.
 *
 * Die Aufnahme schreibt zuerst in einen vorbereiteten Eintrag. Bei Scoped
 * Storage wird dieser erst bei der Veröffentlichung für andere Apps sichtbar.
 */
interface IVideoMediaStore {

   /**
    * Legt einen MediaStore-Eintrag unter Movies an und öffnet
    * ihn zum Schreiben. Bei Scoped Storage bleibt er
    * bis zur Veröffentlichung verborgen.
    * @param groupName Relatives Unterverzeichnis, etwa `A4_02_CameraX`.
    * @param fileName Optionaler Anzeigename. Die Endung lautet `.mp4`.
    * @return Bei Erfolg die URI und den geöffneten Dateideskriptor
    *    in [PendingVideo].
    */
   suspend fun createPendingVideo(
      groupName: String,
      fileName: String? = null,
   ): Result<PendingVideo>

   /**
    * Veröffentlicht die fertig geschriebene Aufnahme. Auf Geräten
    * ohne Scoped Storage ist der Eintrag bereits sichtbar.
    * Bei Erfolg liefert die Funktion dieselbe URI.
    */
   suspend fun publishVideo(videoUri: Uri): Result<Uri>

   /**
    * Löscht den durch [videoUri] bezeichneten Videoeintrag. Ein bereits
    * fehlender Eintrag gilt als erledigt.
    */
   suspend fun deleteVideoFromMediaStore(videoUri: Uri): Result<Unit>
}