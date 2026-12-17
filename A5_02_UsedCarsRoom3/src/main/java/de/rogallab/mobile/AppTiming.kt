package de.rogallab.mobile

// Die Wartezeiten machen Laden und Speichern im Unterricht sichtbar.
// Tests setzen eigene Werte ein.
data class AppTiming(
   val delayRead: Long = Globals.delayRead,
   val delayWrite: Long = Globals.delayWrite,
   val animationDuration: Int = Globals.animationDuration,
)
