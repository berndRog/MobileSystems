package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.PersonDto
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
      imagePath = imageUrl,
   )

fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imageUrl = imagePath,
   )

fun PersonDto.toPersonListItem() = PersonListItem(
   id = id,
   fullName = "$firstName $lastName".trim(),
   email = email,
   phone = phone,
   imagePath = imageUrl,
)

fun PersonDto.toPersonSelectItem() = PersonSelectItem(
   id = id,
   selectionName = listOf(lastName.trim(), firstName.trim())
      .filter(String::isNotBlank)
      .joinToString(", "),
)

/*
 * Didaktik
 * Das Mapping trennt die Schichten. Nur Data kennt PersonDto. Die UI erhält
 * Person, PersonListItem oder PersonSelectItem.
 *
 * imageUrl ist der Name im JSON der API. In der App heißt das Feld weiter
 * imagePath, denn dort steht auch ein lokaler Pfad, solange das Bild noch
 * nicht hochgeladen ist.
 *
 * Lernziele
 * - Sie können Daten zwischen den Schichten mit Extension Functions abbilden.
 * - Sie können den Nutzen getrennter Modelle begründen.
 */
