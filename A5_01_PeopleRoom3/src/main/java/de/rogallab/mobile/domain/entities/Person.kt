package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

/**
 * Domain-Wert für Repository-Operationen und Use Cases ohne Room-Annotationen
 * Die ID bezeichnet dieselbe Person über Bearbeitungen hinweg; imagePath referenziert eine separate Datei.
 * Leere Namensvorgaben erlauben die Konstruktion, ersetzen aber keine Formularvalidierung.
 */
data class Person(
   val firstName: String = "",
   val lastName: String = "",
   val email: String? = "",
   val phone:String? = "",
   val imagePath: String? = null,
   val id: String = newUuid()
) {
   // Anzeigewert; das Trimmen hier ändert keinen der gespeicherten Namen.
   val fullName: String
      get() = "$firstName $lastName".trim()

}

/*
 * Didaktik und Lernziele
 *
 * Die Domain-Entität beschreibt die Person unabhängig von Room und Compose.
 * PersonForm hält Eingaben, PersonDto die Tabellendaten und PersonListItem die
 * Listenanzeige. Mapping verbindet diese Modelle, ohne ihre Aufgaben zu vermischen.
 */
