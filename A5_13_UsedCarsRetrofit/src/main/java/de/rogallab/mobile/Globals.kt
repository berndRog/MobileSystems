package de.rogallab.mobile

object Globals {
   const val delayRead = 1000L
   const val delayWrite = 2000L
   // adb reverse tcp:5082 tcp:5082 leitet den Emulator-Port an UsedCarsApi weiter.
   const val baseUrl = "http://127.0.0.1:5082/"

   // Picker- und Seed-Bilder bleiben nur bis zum erfolgreichen Upload lokal.
   const val imageDirectoryName = "usedcars512"
   const val animationDuration = 1000
}
