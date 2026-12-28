package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

data class Person(
   val firstName: String,
   val lastName: String,
   val id: String = newUuid(),
) {
   // fullName gehört nicht zum Konstruktor. equals vergleicht es deshalb
   // nicht.
   val fullName: String
      get() = "$firstName $lastName".trim()
}