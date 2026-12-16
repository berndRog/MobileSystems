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

   // Hier liegen neue Bilder bis zum Upload an die PeopleApi.
   const val imageDirectoryName = "people510"

   const val animationDuration = 1000
}

/*
 * Didaktik
 * Für ein Gerät bedeutet 127.0.0.1 immer das Gerät selbst. adb reverse leitet
 * den Port 5081 deshalb an den Rechner weiter. Dann erreicht die App die
 * PeopleApi unter derselben Adresse wie der Rechner.
 *
 * Ein Handy im WLAN braucht stattdessen die IP-Adresse des Rechners.
 *
 * Lernziele
 * - Sie können die passende Basis-URL für Emulator und Handy wählen.
 */
