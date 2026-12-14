package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

/**
 * Beschreibt eine Person für Repository und Use Cases.
 * imagePath enthält beim Bearbeiten einen lokalen Dateipfad
 * oder eine vom Server gelieferte HTTP(S)-URL. Die ID ordnet Formular,
 * Schreiboperationen und Listenprojektion derselben Person zu.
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