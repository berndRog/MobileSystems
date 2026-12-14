package de.rogallab.mobile

object Globals {
   // adb devices -l zeigt die verbundenen Geräte.

   // adb reverse tcp:5081 tcp:5081 leitet den Loopback-Port
   // des Emulators an den Mac weiter.
   // Loopback über ADB Reverse
   const val baseUrl = "http://127.0.0.1:5081/"      // ConnectionPolicy.NONE
   // Direkter Zugriff vom AVD
   // const val baseUrl = "http://10.0.2.2:5081/"    // ConnectionPolicy.NONE
   // Zugriff über das lokale WLAN
   // const val baseUrl = "http://192.168.178.57:5081/"  // ConnectionPolicy.LOCAL_NETWORK
   // Internet
   // const val baseUrl = "http:www....:5081/"           // ConnectionPolicy.INTERNET

   // Hier liegen temporäre Bilddateien für den Upload an PeopleImagesApi.
   const val imageDirectoryName = "people510"

   const val animationDuration = 1000
}

/*
 * Didaktik und Lernziele
 *
 * - Retrofit benötigt eine Base-URL, die mit '/' endet.
 * - A5_10 verwendet adb reverse. Dadurch kann der Android-Client
 *     die lokale PeopleImagesApi über 127.0.0.1:5081 ansprechen,
 *     obwohl sie auf dem Mac läuft.
 * - Das lokale Bildverzeichnis nimmt temporäre Picker- und Seed-Dateien
 *     auf. Nach erfolgreichem Upload liefert PeopleImagesApi
 *     die URL des Serverbilds.
 */
