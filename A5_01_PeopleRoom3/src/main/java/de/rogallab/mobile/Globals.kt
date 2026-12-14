package de.rogallab.mobile

/** Voreinstellungen für Datenzugriffe, lokalen Speicher und Navigation. */
object Globals {
   const val delayRead = 1000L
   const val delayWrite = 2000L
   // Die Datenbank speichert Bildpfade. Die Dateien liegen separat
   // in diesem App-Verzeichnis.
   const val imageDirectoryName = "people51"
   const val databaseName = "people51.db"
   // Die Schemaversion beschreibt den Aufbau der Room-Datenbank.
   const val databaseVersion = 1
   const val animationDuration = 1000
}
