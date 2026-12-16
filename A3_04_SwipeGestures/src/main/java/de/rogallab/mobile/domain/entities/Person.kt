package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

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
 * Didaktik
 * Person ist das fachliche Modell der App. Es kennt weder Room noch Compose.
 * Die Domain bleibt dadurch unabhängig von der Technik.
 *
 * Liste, Formular und Repository verwenden hier dieselbe Klasse. Nur die
 * Tabelle hat mit PersonDto ein eigenes Modell.
 *
 * Lernziele
 * - Sie können eine Entity der Domain von einem DTO unterscheiden.
 */
