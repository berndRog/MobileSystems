package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person
import de.rogallab.mobile.domain.readmodels.PersonListItem

/** Domain-Entität laden, ohne Room-Annotationen an ihre Verwender weiterzugeben. */
fun PersonDto.toPerson(): Person =
   Person(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

/** Einen bereits vorbereiteten Domain-Stand auf die Persistenzdarstellung abbilden. */
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imagePath,
   )

/** Eine Zeile direkt auf das Listenelement projizieren, ohne ein bearbeitbares Formular aufzubauen. */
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
