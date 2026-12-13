package de.rogallab.mobile

/** Module-specific defaults for demonstration timing, storage identity and animations. */
object Globals {
   const val delayRead = 1000L
   const val delayWrite = 2000L
   // Database rows contain paths to files stored separately in this app directory.
   const val imageDirectoryName = "people51"
   const val databaseName = "people51.db"
   // Room's schema version is independent of image files and UI state.
   const val databaseVersion = 1
   const val animationDuration = 1000
}
