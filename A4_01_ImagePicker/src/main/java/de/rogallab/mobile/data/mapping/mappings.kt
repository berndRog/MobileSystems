package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.shared.data.local.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem

/** Überträgt Werte aus der Room-Zeile in die Domain-Entität. */
fun PersonDto.toPerson(): Person =
   Person(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

/** Überträgt die Werte der Domain-Entität in das Room-DTO. */
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

/** Erzeugt die Listenprojektion direkt aus der Tabellenzeile. */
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
 * Diese Mapper kopieren Werte; sie führen weder Validierung
 * noch Dateioperationen aus.
 */
