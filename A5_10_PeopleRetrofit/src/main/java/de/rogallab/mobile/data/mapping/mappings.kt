package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem

// Serverbildreferenz auf das bearbeitbare Domain-Modell abbilden.
fun PersonDto.toPerson(): Person =
   Person(
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imageUrl,
      id = id,
   )

// Werte nach JSON kopieren; Bildänderungen verwenden separate Serverendpunkte.
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imageUrl = imagePath,
   )

// Response direkt projizieren; Listenabrufe benötigen keine Domain-Entität.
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
