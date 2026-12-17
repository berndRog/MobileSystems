package de.rogallab.mobile

object Globals {
   const val delayRead = 500L
   const val delayWrite = 750L
   // Room speichert nur Bildpfade. Die Dateien liegen in diesem Verzeichnis.
   const val imageDirectoryName = "usedcars52"
   const val databaseName = "usedcars52.db"
   // Eine Änderung am Schema braucht eine neue Version.
   const val databaseVersion = 3
   const val animationDuration = 1000
}
