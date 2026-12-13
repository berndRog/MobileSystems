package de.rogallab.mobile.shared.domain.images

interface IImageEdit {

   // Startet eine Edit-Session mit den aktuell in der Entität gespeicherten Bildern.
   fun start(imagePaths: List<String>)

   // Ersetzt die aktuelle Auswahl.
   suspend fun replace(imagePaths: List<String>): List<String>

   // Fügt der aktuellen Auswahl Bilder hinzu.
   suspend fun add(imagePaths: List<String>): List<String>

   // Entfernt ein Bild aus der aktuellen Auswahl.
   suspend fun remove(imagePath: String): List<String>

   // Schließt ein erfolgreiches Save ab.
   suspend fun commit()

   // Verwirft die Edit-Session.
   suspend fun discard()

}