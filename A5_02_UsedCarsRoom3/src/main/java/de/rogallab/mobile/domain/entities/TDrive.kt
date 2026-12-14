package de.rogallab.mobile.domain.entities

import kotlin.time.Instant

// Domain-Entität für eine Probefahrt.
// Fahrer und Fahrzeug sind Pflichtangaben.
// Unvollständige Eingaben bleiben bis zur Prüfung im TDriveForm.
data class TDrive(
   val id: String,
   val personId: String,      // Fahrer
   val carId: String,
   val start: Instant,
   val isCompleted: Boolean,
)