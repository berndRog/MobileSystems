package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Bildet den JSON-Vertrag der UsedCarsApi ab.
@Serializable
data class CarDto(
   val id: String,
   val manufacturer: String,
   val model: String,
   val price: Int? = null,
   // Die Reihenfolge bleibt erhalten. Die erste URL ist das Hauptbild.
   val imageUrls: List<String> = emptyList(),
   val personId: String,
)
