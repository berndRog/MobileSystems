package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

/**
 * Domain value used by repository operations and use cases, without transport annotations.
 * The id identifies the same person across edits; imagePath references a separate file.
 * Empty name defaults permit construction but do not replace form validation.
 */
data class Person(
   val firstName: String = "",
   val lastName: String = "",
   val email: String? = "",
   val phone:String? = "",
   val imagePath: String? = null,
   val id: String = newUuid()
) {
   val fullName: String
      get() = "$firstName $lastName".trim()

}

/*
 * Didaktik und Lernziele
 *
 * Die Domain-Entität beschreibt die Person unabhängig von HTTP und Compose.
 * PersonForm hält Eingaben, PersonDto den JSON-Vertrag und PersonListItem die
 * Listenanzeige. Mapping verbindet diese Modelle, ohne ihre Aufgaben zu vermischen.
 */
