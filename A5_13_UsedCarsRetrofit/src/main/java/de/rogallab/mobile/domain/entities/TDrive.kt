package de.rogallab.mobile.domain.entities

import kotlin.time.Instant

// Domain-Entität für eine Probefahrt.
// Hier existieren nur gültige Probefahrten: Fahrer und Fahrzeug sind erforderlich.
// Unvollständige Eingaben liegen in TDriveForm (UI-Modell).
data class TDrive(
   val id: String,
   val personId: String,      // driver
   val carId: String,
   val start: Instant,
   val isCompleted: Boolean,
)