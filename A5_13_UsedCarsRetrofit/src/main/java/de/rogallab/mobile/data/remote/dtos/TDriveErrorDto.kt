package de.rogallab.mobile.data.remote.dtos

import de.rogallab.mobile.data.remote.InstantAsStringSerializer
import kotlinx.serialization.Serializable
import kotlin.time.Instant

// Zusatzfelder der Fehlerantwort, wenn der Server eine Probefahrt ablehnt.
// Weitere Felder wie title oder detail braucht die App nicht.
@Serializable
internal data class TDriveErrorDto(
   val code: String,
   // Nur bei einem gebuchten Auto nennt der Server die nächste freie Zeit.
   @Serializable(with = InstantAsStringSerializer::class)
   val freeFrom: Instant? = null,
)
