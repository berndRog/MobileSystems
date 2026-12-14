package de.rogallab.mobile

/**
 * Konfiguriert Animationsdauer und didaktische Wartezeiten.
 * Tests können eigene Werte einsetzen.
 */
data class AppTiming(
   val animationDuration: Int = Globals.animationDuration,
   val delayRead: Long = Globals.delayRead,
   val delayWrite: Long = Globals.delayWrite,
)
