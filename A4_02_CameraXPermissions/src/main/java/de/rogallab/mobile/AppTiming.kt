package de.rogallab.mobile

// Die Animationsdauer macht den Wechsel zwischen Kamera und Viewer sichtbar.
// Tests setzen eigene Werte ein.
data class AppTiming(
   val animationDuration: Int = Globals.animationDuration,
)
