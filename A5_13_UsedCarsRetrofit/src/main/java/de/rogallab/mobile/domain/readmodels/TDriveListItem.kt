package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable
import kotlin.time.Instant

// Werte für eine Zeile der Probefahrten. Beide Namen liefert der JOIN.
@Immutable
data class TDriveListItem(
   val id: String,
   val driverFullName: String,
   val carDisplayName: String,
   val start: Instant,
   val isCompleted: Boolean,
)
