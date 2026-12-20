package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto


fun PersonDto.toPerson(): Person = Person(
   firstName = firstName,
   lastName = lastName,
   id = id
)

fun Person.toPersonDto(): PersonDto = PersonDto(
   firstName = firstName,
   lastName = lastName,
   // Die Liste kennt nur Namen. Die übrigen Spalten bleiben leer.
   email = null,
   phone = null,
   imagePath = null,
   id = id,
)

/*
 * Didaktik
 * PersonDto passt zur Tabelle und gehört zu PeopleData. Person gehört zur
 * Domain der App. Das Mapping verbindet beide Modelle. ViewModel und Screen
 * kennen nur Person.
 *
 * Der Preis dafür ist etwas zusätzlicher Code. Extension Functions halten ihn
 * klein und gut lesbar.
 *
 * Lernziele
 * - Sie können Daten zwischen den Schichten mit Extension Functions abbilden.
 */
