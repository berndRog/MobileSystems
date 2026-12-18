package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Eine fertige Zeile der Autoliste. Der Server verbindet Auto, Verkäufer
// und Hauptbild.
@Serializable
data class CarListItemDto(
   val id: String,
   val displayName: String,
   val primaryImageUrl: String? = null,
   val price: Int? = null,
   val sellerFullName: String? = null,
)
