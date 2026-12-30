package de.rogallab.mobile

object Globals {
   const val databaseName = "news512paging.db"
   // Eine Änderung am Schema braucht eine neue Version.
   const val databaseVersion = 1

   const val baseUrl = "https://newsapi.org/"
   const val language = "de"

   // So viele Artikel enthält eine Seite.
   const val pageSize = 20
   // Der kostenlose Zugang liefert pro Suche höchstens 100 Treffer.
   const val maxResults = 100

   const val animationDuration = 1000
}
