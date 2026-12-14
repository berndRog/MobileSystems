package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable
import kotlin.time.Instant

// Projektion für eine Zeile der Probefahrtenliste.
// Die SQL-Abfrage liefert die Namen von Fahrer und Fahrzeug.
@Immutable
data class TDriveListItem(
   val id: String,
   val driverFullName: String,
   val carDisplayName: String,
   val start: Instant,
   val isCompleted: Boolean,
)
