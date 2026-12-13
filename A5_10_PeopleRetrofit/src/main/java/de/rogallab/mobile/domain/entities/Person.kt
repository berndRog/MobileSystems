package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

/**
 * Domain value independent of Retrofit and JSON annotations.
 * imagePath holds a local file while editing or a server-owned HTTP(S) URL after loading.
 * The stable id connects the form, repository operations and list projection.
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