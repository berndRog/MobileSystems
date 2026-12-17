package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem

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


fun PersonDto.toPersonSelectItem(): PersonSelectItem =
   PersonSelectItem(
      id = id,
      selectionName = listOf(lastName.trim(), firstName.trim())
         .filter { namePart -> namePart.isNotBlank() }
         .joinToString(", "),
   )

/*
 * Didaktik
 * Das Mapping trennt die Schichten. Nur Data kennt PersonDto. Die UI erhält
 * Person, PersonListItem oder PersonSelectItem.
 *
 * Jede Ansicht bekommt genau die Werte, die sie zeigt. Die Liste braucht
 * Kontaktdaten und Bild. Die Auswahl des Verkäufers braucht nur einen Namen,
 * der sich gut sortieren lässt.
 *
 * Lernziele
 * - Sie können Daten zwischen den Schichten mit Extension Functions abbilden.
 * - Sie können den Nutzen getrennter Modelle begründen.
 */
