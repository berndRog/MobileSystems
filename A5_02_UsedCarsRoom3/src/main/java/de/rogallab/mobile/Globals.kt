package de.rogallab.mobile

object Globals {
   // Room speichert nur Bildpfade. Die Dateien liegen in diesem Verzeichnis.
   const val imageDirectoryName = "usedcars52"
   const val databaseName = "usedcars52.db"
   // Eine Änderung am Schema braucht eine neue Version.
   const val databaseVersion = 3
   const val delayRead = 500L
   const val delayWrite = 750L
   // Die lange Dauer zeigt die Übergänge beim Navigieren in Zeitlupe.
   const val animationDuration = 1000
}
