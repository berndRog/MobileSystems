package de.rogallab.mobile

object Globals {
   const val databaseName = "news511.db"
   // Eine Änderung am Schema braucht eine neue Version.
   const val databaseVersion = 1

   const val baseUrl = "https://newsapi.org/"
   const val language = "de"

   // Die App lädt pro Suche nur eine Seite mit höchstens so vielen Artikeln.
   const val pageSize = 20

   const val animationDuration = 1000
}
