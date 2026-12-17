package de.rogallab.mobile.domain

// Das Fahrzeug hat schon eine Probefahrt in zu geringem Abstand.
class CarAlreadyBookedException : Exception("The car is already booked at this time.")
