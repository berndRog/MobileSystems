package de.rogallab.mobile

/** Artificial delays for demonstrations; tests can supply shorter durations. */
data class AppTiming(
   val animationDuration: Int = Globals.animationDuration,
   val delayRead: Long = Globals.delayRead,
   val delayWrite: Long = Globals.delayWrite,
)
