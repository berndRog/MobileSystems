package de.rogallab.mobile

/** Voreinstellungen für Datenzugriffe, lokalen Speicher und Navigation. */
object Globals {
   const val delayRead = 1000L
   const val delayWrite = 2000L
   // Die Datenbank speichert Bildpfade. Die Dateien liegen separat
   // in diesem App-Verzeichnis.
   const val imageDirectoryName = "people41"
   const val databaseName = "people41.db"
   const val animationDuration = 1000
}
