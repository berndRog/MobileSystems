package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto


fun PersonDto.toPerson(): Person = Person(
   firstName = firstName,
   lastName = lastName,
   email = email,
   phone = phone,
   imagePath = imagePath,
   id = id
)

fun Person.toPersonDto(): PersonDto = PersonDto(
   firstName = firstName,
   lastName = lastName,
   email = email,
   phone = phone,
   imagePath = imagePath,
   id = id
)

/*
 * Didaktik
 * PersonDto passt zur Tabelle und gehört zu PeopleData. Person gehört zur
 * Domain der App. Das Mapping verbindet beide Modelle. ViewModel und Screen kennen nur
 * Person.
 *
 * Der Preis dafür ist etwas zusätzlicher Code. Extension Functions halten ihn
 * klein und gut lesbar. Das Mapping kopiert nur Werte. Es prüft keine Eingaben
 * und greift auf keine Dateien zu.
 *
 * Lernziele
 * - Sie können Daten zwischen den Schichten mit Extension Functions abbilden.
 * - Sie können den Nutzen getrennter Modelle begründen.
 */
