package de.rogallab.mobile

/** Künstliche Verzögerungen für Demonstrationen; Tests können kürzere Zeiten vorgeben. */
data class AppTiming(
   val delayRead: Long = Globals.delayRead,
   val delayWrite: Long = Globals.delayWrite,
   val animationDuration: Int = Globals.animationDuration,
)
