package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

data class Person(
   val firstName: String,
   val lastName: String,
   val email: String? = null,
   val phone: String? = null,
   val imagePath: String? = null,
   val id: String = newUuid(),
) {
   val fullName: String
      get() = "$firstName $lastName".trim()

}

/*
 * Didaktik
 * Person ist das fachliche Modell der App. Es kennt weder Retrofit noch
 * Compose. Die Domain bleibt dadurch unabhängig von der Technik.
 *
 * Eine Person erscheint in fünf Formen. PersonForm hält die Eingaben. Person
 * beschreibt den geprüften Datensatz. PersonDto beschreibt das JSON der API.
 * PersonListItem enthält die Werte der Liste. PersonSelectItem enthält den
 * Namen für die Auswahl von Verkäufer und Fahrer.
 *
 * Vor- und Nachname haben keinen Default. Eine Person ohne Namen ist
 * ungültig, deshalb verlangt der Compiler beide Werte. E-Mail und Telefon
 * sind optional. null bedeutet „nicht angegeben“. Das Formular zeigt dafür
 * einen leeren Text, siehe PersonInputMapping.
 *
 * Lernziele
 * - Sie können die fünf Personenmodelle ihren Schichten zuordnen.
 */
