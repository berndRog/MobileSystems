package de.rogallab.mobile

object Globals {
   const val delayRead = 1000L
   const val delayWrite = 2000L
   // Room speichert nur Bildpfade. Die Dateien liegen in diesem Verzeichnis.
   const val imageDirectoryName = "people51"
   const val databaseName = "people51.db"
   // Eine Änderung am Schema braucht eine neue Version.
   const val databaseVersion = 1
   const val animationDuration = 1000
}
