package de.rogallab.mobile

object Globals {
   const val delayRead = 1000L
   const val delayWrite = 2000L

   // Show devices adb devices -l

   // adb reverse tcp:5081 tcp:5081 forwards this emulator loopback port to the Mac.
   // localhost via ADB Reverse
   const val baseUrl = "http://127.0.0.1:5081/"      // ConnectionPolicy.NONE
   // AVD direct
   // const val baseUrl = "http://10.0.2.2:5081/"    // ConnectionPolicy.NONE
   // Local WiFi (WLAN)
   // const val baseUrl = "http://192.168.178.57:5081/"  // ConnectionPolicy.LOCAL_NETWORK
   // Internet
   // const val baseUrl = "http:www....:5081/"           // ConnectionPolicy.INTERNET

   // New picker images remain here only until PeopleImagesApi has stored them.
   const val imageDirectoryName = "people510"

   const val animationDuration = 1000
}

/*
 * Didaktik und Lernziele
 *
 * - Retrofit benötigt eine Base-URL, die mit '/' endet.
 * - A5_10 verwendet adb reverse. Dadurch kann der Android-Client die lokale
 *   PeopleImagesApi über 127.0.0.1:5081 ansprechen, obwohl sie auf dem Mac läuft.
 * - Das lokale Bildverzeichnis enthält nur temporäre Picker- und Seed-Dateien.
 *   Nach dem Upload liefert PeopleImagesApi eine dauerhaft erreichbare ImageUrl.
 */
