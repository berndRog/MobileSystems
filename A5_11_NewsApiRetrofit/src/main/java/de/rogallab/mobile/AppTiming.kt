package de.rogallab.mobile

/** Künstliche Verzögerungen für Demonstrationen; Tests können kürzere Zeiten vorgeben. */
data class AppTiming(
   val animationDuration: Int = Globals.animationDuration,
   val delayRead: Long = Globals.delayRead,
   val delayWrite: Long = Globals.delayWrite,
)
