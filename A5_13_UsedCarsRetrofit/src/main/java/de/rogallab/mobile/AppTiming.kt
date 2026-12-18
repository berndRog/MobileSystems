package de.rogallab.mobile

// Die Animationsdauer gilt unabhängig von der Laufzeit der REST-Requests.
data class AppTiming(
   val animationDuration: Int = Globals.animationDuration,
)
