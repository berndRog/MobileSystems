package de.rogallab.mobile

// Configure navigation transitions independently of REST operations.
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
