package de.rogallab.mobile.domain

import kotlin.time.Instant

// Das Fahrzeug hat schon eine Probefahrt in zu geringem Abstand.
// freeFrom ist die nächste freie Startzeit.
class CarAlreadyBookedException(
   val freeFrom: Instant,
) : Exception("The car is already booked at this time.")
