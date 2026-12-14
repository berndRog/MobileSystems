package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem

// Überträgt Werte aus der HTTP-Response in die Domain-Entität.
fun PersonDto.toPerson(): Person =
   Person(
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imageUrl,
      id = id,
   )

// Vorlage für JSON-Requests. Bilddateien werden über separate
// Endpoints übertragen.
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imageUrl = imagePath,
   )

// Erzeugt die Listenprojektion direkt aus dem Remote-DTO.
fun PersonDto.toPersonListItem(): PersonListItem =
   PersonListItem(
      id = id,
      fullName = "$firstName $lastName".trim(),
      email = email,
      phone = phone,
      imagePath = imageUrl,
   )

/*
 * Didaktik und Lernziele
 *
 * Listen: Remote-DTO -> ListItem -> UiState.
 * Detail und Schreiben: Remote-DTO <-> Person <-> PersonForm.
 * Die DTO-Namen und der HTTP-Vertrag bleiben unverändert.
 */
