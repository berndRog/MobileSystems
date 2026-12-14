package de.rogallab.mobile

/**
 * Konfiguriert didaktische Wartezeiten und die Animationsdauer.
 * Tests können eigene Werte einsetzen.
 */
data class AppTiming(
   val delayRead: Long = Globals.delayRead,
   val delayWrite: Long = Globals.delayWrite,
   val animationDuration: Int = Globals.animationDuration,
)
