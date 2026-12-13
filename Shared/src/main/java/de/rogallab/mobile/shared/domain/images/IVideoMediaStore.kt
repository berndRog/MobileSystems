package de.rogallab.mobile.shared.domain.images

import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.Closeable

/**
 * Ein Videoeintrag, der bereits im MediaStore existiert, aber noch nicht sichtbar ist
 * für andere Apps.
 *
 * @property uri Content-Uri des verborgenen MediaStore-Eintrags.
 * @property fileDescriptor Schreibbarer Descriptor des Eintrags mit Suchpositionierung.
 *
 * Der Descriptor muss nach dem Schreiben geschlossen werden. Das Schließen des
 * PendingVideo erledigt genau dies.
 */
class PendingVideo(
   val uri: Uri,
   val fileDescriptor: ParcelFileDescriptor,
) : Closeable {

   override fun close() {
      // Doppeltes Schließen oder Schließen nach einem Fehler darf den Aufrufer niemals abstürzen lassen.
      runCatching { fileDescriptor.close() }
   }
}

/**
 * Stellt Videooperationen für den gemeinsamen Android-MediaStore bereit.
 *
 * Videos entstehen in zwei Schritten: Zuerst wird ein verborgener Eintrag erstellt und gefüllt,
 * danach wird er veröffentlicht. Nur veröffentlichte Videos sind für Galerie-Apps sichtbar.
 */
interface IVideoMediaStore {

   // Erzeugt einen verborgenen MediaStore-Eintrag unterhalb der öffentlichen Movies-Sammlung und
   // öffnet ihn zum Schreiben.
   //
   // groupName: Unterverzeichnis von Movies, zum Beispiel "A4_02_CameraX".
   // fileName: Optionaler öffentlicher Name. Die Erweiterung ist immer ".mp4".
   // result<PendingVideo> mit Content-Uri und schreibbarem Descriptor.
   suspend fun createPendingVideo(
      groupName: String,
      fileName: String? = null,
   ): Result<PendingVideo>

   // Macht ein vollständig geschriebenes Video für andere Apps sichtbar.
   suspend fun publishVideo(videoUri: Uri): Result<Uri>

   // Löscht eine konkrete MediaStore-Video-Uri im Besitz der App.
   // Ein fehlendes Element gilt als bereits gelöscht.
   suspend fun deleteVideoFromMediaStore(videoUri: Uri): Result<Unit>
}