package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.peopledata.data.local.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem

fun PersonDto.toPerson(): Person =
   Person(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

fun PersonDto.toPersonListItem(): PersonListItem =
   PersonListItem(
      id = id,
      fullName = "$firstName $lastName",
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

/*
 * Didaktik
 * Jede Schicht verwendet ihr eigenes Modell. PersonDto passt zur Tabelle und
 * gehört zu PeopleData. Person gehört zur Domain der App und PersonListItem
 * zur Liste. Das Mapping verbindet die Modelle.
 *
 * Der Preis dafür ist etwas zusätzlicher Code. Extension Functions halten ihn
 * klein und gut lesbar. Das Mapping kopiert nur Werte. Es prüft keine
 * Eingaben und greift auf keine Dateien zu.
 *
 * Lernziele
 * - Sie können Daten zwischen den Schichten mit Extension Functions abbilden.
 * - Sie können den Nutzen getrennter Modelle begründen.
 */
