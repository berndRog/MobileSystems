package de.rogallab.mobile

object Globals {
   // Geräte anzeigen: adb devices -l

   // adb reverse tcp:5081 tcp:5081 leitet diesen Emulator-Loopback-Port an den Mac weiter.
   // localhost über ADB Reverse
   const val baseUrl = "http://127.0.0.1:5081/"      // ConnectionPolicy.NONE
   // AVD direkt
   // const val baseUrl = "http://10.0.2.2:5081/"    // ConnectionPolicy.NONE
   // Local WiFi (WLAN)
   // const val baseUrl = "http://192.168.178.57:5081/"  // ConnectionPolicy.LOCAL_NETWORK
   // Internet
   // const val baseUrl = "http:www....:5081/"           // ConnectionPolicy.INTERNET

   // Neue Picker-Bilder bleiben nur bis zur Speicherung durch PeopleImagesApi hier.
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
