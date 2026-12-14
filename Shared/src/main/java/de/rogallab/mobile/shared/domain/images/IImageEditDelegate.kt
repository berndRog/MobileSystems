package de.rogallab.mobile.shared.domain.images

import android.net.Uri

/**
 * Verbindet Dateiimport und Bildauswahl für eine Editor-Session.
 * Der Aufrufer koordiniert Änderungen an der Auswahl nacheinander.
 */
interface IImageEditDelegate {
   fun start(originalPaths: List<String>)
   /**
    * Kopiert Bilder aus den URIs in den privaten Speicher und übernimmt
    * die erfolgreichen Importe. Bei einem Teilfehler zählt [ImageChange]
    * die fehlgeschlagenen Kopiervorgänge. Wenn alle Kopien fehlschlagen,
    * liefert die Funktion einen Fehler. Cancellation wird weitergegeben.
    */
   suspend fun importGallery(uris: List<Uri>): Result<ImageChange>
   /**
    * Verarbeitet den bestätigten Pfad einer Kameraaufnahme. Die Implementierung
    * darf wiederholte Ergebnisse für denselben Pfad ignorieren.
    */
   suspend fun acceptCamera(path: String): Result<ImageChange>
   /**
    * Gibt eine vorläufige Kameraaufnahme zur Bereinigung frei,
    * sofern der Pfad noch nicht übernommen wurde. Das Result zeigt
    * einen Fehler der Bereinigung an.
    */
   suspend fun rejectCamera(path: String): Result<Unit>
   suspend fun remove(path: String): Result<ImageChange>
   suspend fun discard(): Result<Unit>
}
