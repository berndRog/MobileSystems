package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable
import kotlin.time.Instant

// Projektion einer Zeile der Probefahrtenliste.
// Fahrer- und Fahrzeugnamen werden durch die Abfrage aufgelöst, nicht durch die UI.
@Immutable
data class TDriveListItem(
   val id: String,
   val driverFullName: String,
   val carDisplayName: String,
   val start: Instant,
   val isCompleted: Boolean,
)
