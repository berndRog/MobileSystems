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
 * Didaktik
 * Jede Schicht verwendet ihr eigenes Modell. PersonDto passt zum JSON der API,
 * Person zur Domain und PersonListItem zur Liste. Ändert die API ein Feld,
 * betrifft das zuerst nur das DTO und dieses Mapping.
 *
 * Im JSON heißt das Feld imageUrl, in der Domain imagePath. imagePath enthält
 * eine URL des Servers oder den Pfad einer neuen lokalen Datei. Das Mapping
 * kopiert nur den Wert. PersonUcSave ersetzt einen lokalen Pfad vorher durch
 * die URL.
 *
 * Lernziele
 * - Sie können Daten zwischen den Schichten mit Extension Functions abbilden.
 * - Sie können den Nutzen getrennter Modelle begründen.
 */
