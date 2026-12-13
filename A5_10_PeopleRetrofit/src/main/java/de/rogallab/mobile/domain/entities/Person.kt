package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

/**
 * Domain-Wert unabhängig von Retrofit und JSON-Annotationen.
 * imagePath enthält beim Bearbeiten eine lokale Datei oder nach dem Laden eine serververwaltete HTTP(S)-URL.
 * Die stabile ID verbindet Formular, Repository-Operationen und Listenprojektion.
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