package de.rogallab.mobile

/**
 * Konfiguriert die Animationsdauer der Navigation.
 * Tests können einen eigenen Wert einsetzen.
 */
data class AppTiming(
   val animationDuration: Int = Globals.animationDuration,
)
