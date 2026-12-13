package de.rogallab.mobile

/** Modulspezifische Vorgaben für Demonstrationszeiten, Speicheridentität und Animationen */
object Globals {
   const val delayRead = 1000L
   const val delayWrite = 2000L
   // Datenbankzeilen enthalten Pfade auf separat in diesem App-Verzeichnis gespeicherte Dateien.
   const val imageDirectoryName = "people51"
   const val databaseName = "people51.db"
   // Rooms Schemaversion ist unabhängig von Bilddateien und UI-State.
   const val databaseVersion = 1
   const val animationDuration = 1000
}
