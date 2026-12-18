package de.rogallab.mobile.data.remote.dtos

import de.rogallab.mobile.data.remote.InstantAsStringSerializer
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
internal data class TDriveConflictDto(
   val code: String,
   @Serializable(with = InstantAsStringSerializer::class)
   val freeFrom: Instant,
)
