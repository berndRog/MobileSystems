package de.rogallab.mobile.domain.entities

import de.rogallab.mobile.shared.domain.utilities.newUuid

/**
 * Beschreibt eine Person für Repository und Use Cases. Die ID bleibt
 * bei Bearbeitungen gleich. imagePath verweist auf eine separate Datei.
 * Leere Standardwerte erlauben die Erzeugung der Entität. Vor Save prüft
 * das ViewModel die Formularwerte.
 */
data class Person(
   val firstName: String = "",
   val lastName: String = "",
   val email: String? = "",
   val phone:String? = "",
   val imagePath: String? = null,
   val id: String = newUuid()
) {
   // Der Anzeigewert lässt die einzelnen gespeicherten Namen unverändert.
   val fullName: String
      get() = "$firstName $lastName".trim()

}

/*
 * Didaktik und Lernziele
 *
 * Die Domain-Entität beschreibt die Person unabhängig von Room und Compose.
 * PersonForm hält Eingaben, PersonDto die Tabellendaten
 * und PersonListItem die Listenanzeige. Mapping verbindet diese Modelle,
 * ohne ihre Aufgaben zu vermischen.
 */
