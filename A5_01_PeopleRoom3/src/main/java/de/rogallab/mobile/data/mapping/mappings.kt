package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem

/** Load a domain entity without exposing Room annotations to its consumers. */
fun PersonDto.toPerson(): Person =
   Person(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

/** Transfer an already prepared domain snapshot to the persistence representation. */
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

/** Project a row directly for the list, without constructing an editable form. */
fun PersonDto.toPersonListItem(): PersonListItem =
   PersonListItem(
      id = id,
      fullName = "$firstName $lastName",
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

/*
 * Didaktik und Lernziele
 *
 * DTO, Domain und Listenprojektion haben unterschiedliche Aufgaben.
 * Die expliziten Extension-Funktionen zeigen die jeweilige Modellgrenze.
 * Diese Mapper kopieren Werte; sie führen weder Validierung noch Dateioperationen aus.
 */
