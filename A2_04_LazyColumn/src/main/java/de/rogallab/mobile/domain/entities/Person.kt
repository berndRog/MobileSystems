package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

data class Person(
   val firstName: String,
   val lastName: String,
   val id: String = newUuid(),
) {
   // fullName nicht im Konstruktor: equals vergleicht es nicht
   val fullName: String
      get() = "$firstName $lastName".trim()
}