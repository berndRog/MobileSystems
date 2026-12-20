package de.rogallab.mobile.ui.people.create_detail

import de.rogallab.mobile.domain.entities.Person

data class PersonForm(
   val firstName: String = "",
   val lastName: String = "",
) {
   // Getrimmt wird erst beim Speichern, damit „Anna Lena“ tippbar bleibt.
   fun toPerson(): Person = Person(
      firstName = firstName.trim(),
      lastName = lastName.trim(),
   )
}
