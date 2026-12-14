package de.rogallab.mobile.shared.domain.images

/**
 * Hält die ursprüngliche und die aktuelle Bildauswahl einer Editor-Session.
 * Der Aufrufer verarbeitet Änderungen nacheinander und speichert
 * die fachlichen Daten selbst.
 */
interface IImageEdit {

   /**
    * Beginnt eine Session mit den bereits gespeicherten Pfaden der Entität.
    */
   fun start(imagePaths: List<String>)

   /**
    * Ersetzt die Auswahl und liefert die aktuellen Pfade. Der Aufrufer kann die
    * zurückgegebene Auswahl in seinen UiState übernehmen.
    */
   suspend fun replace(imagePaths: List<String>): List<String>

   /**
    * Ergänzt die Auswahl und liefert alle aktuell ausgewählten Pfade.
    */
   suspend fun add(imagePaths: List<String>): List<String>

   /**
    * Entfernt [imagePath] aus der Auswahl und liefert die verbleibenden Pfade.
    * Ein bestehendes Original bleibt bis zum erfolgreichen Speichern erhalten.
    */
   suspend fun remove(imagePath: String): List<String>

   /**
    * Übernimmt die aktuelle Auswahl als neuen Ausgangszustand.
    * Der Aufrufer ruft diese Funktion erst nach erfolgreichem Speichern auf.
    * Abgewählte Originale können jetzt gelöscht werden.
    */
   suspend fun commit()

   /**
    * Setzt die Auswahl auf die Pfade am Beginn der Session
    * oder nach dem letzten Commit zurück. Dateien, die in der aktuellen Auswahl
    * hinzugekommen sind, versucht die Implementierung zu löschen.
    */
   suspend fun discard()

}