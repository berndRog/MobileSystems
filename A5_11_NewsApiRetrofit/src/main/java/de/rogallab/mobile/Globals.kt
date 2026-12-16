package de.rogallab.mobile

object Globals {
   const val animationDuration = 1000
   const val databaseName = "news511.db"
   // Eine Änderung am Schema braucht eine neue Version.
   const val databaseVersion = 1
   const val baseUrl = "https://newsapi.org/"
   // Die App lädt pro Suche nur eine Seite mit höchstens so vielen Artikeln.
   const val pageSize = 20
   const val language = "de"
}
