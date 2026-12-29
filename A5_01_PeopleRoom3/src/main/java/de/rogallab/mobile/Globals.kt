package de.rogallab.mobile

object Globals {
   // Room speichert nur Bildpfade. Die Dateien liegen in diesem Verzeichnis.
   const val imageDirectoryName = "people51"
   const val databaseName = "people51.db"
   // Eine Änderung am Schema braucht eine neue Version.
   const val databaseVersion = 1
   const val delayRead = 1000L
   const val delayWrite = 2000L
   // Die lange Dauer zeigt die Übergänge beim Navigieren in Zeitlupe.
   const val animationDuration = 1000
}
