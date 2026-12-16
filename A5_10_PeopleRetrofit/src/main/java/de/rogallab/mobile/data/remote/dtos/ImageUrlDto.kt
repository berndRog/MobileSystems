package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Die API liefert die absolute URL des hochgeladenen Bildes.
@Serializable
data class ImageUrlDto(
   val imageUrl: String,
)
