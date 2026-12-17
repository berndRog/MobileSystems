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
 * Eine Person erscheint in drei Formen. PersonForm hält die Eingaben. Person
 * beschreibt den geprüften Datensatz. PersonDto ist eine Zeile der Tabelle.
 *
 * Die Liste braucht kein eigenes Modell. Sie zeigt fast alle Werte einer
 * Person.
 *
 * Lernziele
 * - Sie können die drei Personenmodelle ihren Schichten zuordnen.
 */
