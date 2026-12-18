package de.rogallab.mobile.data.remote.dtos

import de.rogallab.mobile.data.remote.InstantAsStringSerializer
import kotlinx.serialization.Serializable
import kotlin.time.Instant

// Eine fertige Zeile der Liste der Probefahrten
@Serializable
data class TDriveListItemDto(
   val id: String,
   val driverFullName: String,
   val carDisplayName: String,
   @Serializable(with = InstantAsStringSerializer::class)
   val start: Instant,
   val isCompleted: Boolean,
)
