package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Bildet den JSON-Vertrag der UsedCarsApi ab.
@Serializable
data class PersonDto(
   val id: String,
   val firstName: String,
   val lastName: String,
   val email: String? = null,
   val phone: String? = null,
   val imageUrl: String? = null,
)

/*
 * Didaktik
 * PersonDto beschreibt das JSON der UsedCarsApi. @Serializable erzeugt beim
 * Kompilieren den Code für die Umwandlung. Das DTO bleibt in der Data-Schicht.
 * Die Domain kennt weder JSON noch Retrofit.
 *
 * Json aus Shared lässt null-Werte weg. Ein fehlendes imageUrl bedeutet für die
 * API: Diese Person hat kein Bild.
 *
 * Lernziele
 * - Sie können ein DTO mit kotlinx.serialization beschreiben.
 * - Sie können ein DTO von einer Entity der Domain unterscheiden.
 */
