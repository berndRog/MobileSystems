package de.rogallab.mobile

// Die Animationsdauer gilt unabhängig von der Laufzeit der REST-Requests.
data class AppTiming(
   val animationDuration: Int = Globals.animationDuration,
)

/*
 * Didaktik und Lernziele
 *
 * AppTiming steuert ausschließlich die Dauer der Navigationstransitionen.
 * REST-Lese- und Schreiboperationen enthalten keine künstlichen Wartezeiten.
 * Tests koordinieren laufende Requests durch kontrollierte Gates.
 */
