package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

@Serializable
data class SourceDto(
// val id: Any? = null,      // :String? mostly null -> not used
   val name: String? = null,
)
