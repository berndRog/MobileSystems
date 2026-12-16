package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

// Bildet den JSON-Vertrag der PeopleApi ab.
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
 * Didaktik und Lernziele
 *
 * - PersonDto bildet den JSON-Vertrag der WebAPI ab und bleibt
 *    in der Data-Schicht.
 * - @Serializable erzeugt die für kotlinx.serialization
 *    benötigte Serialisierung.
 * - Die Domain verwendet weiterhin Person und kennt weder Retrofit noch JSON.
 * - imageUrl ist optional. Create und Update senden die URL eines zuvor
 *   hochgeladenen Bildes. Ohne Wert lässt Json das Feld weg. Die API wertet
 *   das als kein Bild.
 */
