package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person

/** Map the server's imageUrl into the domain's shared image reference property. */
fun PersonDto.toPerson(): Person =
   Person(
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imageUrl,
      id = id,
   )

/** Copy values to JSON; repository writes clear imagePath for server-managed images. */
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imageUrl = imagePath,
   )

/** Project the current domain snapshot for display without another request. */
fun Person.toPersonListItem(): de.rogallab.mobile.domain.readmodels.PersonListItem =
   de.rogallab.mobile.domain.readmodels.PersonListItem(
      id = id,
      fullName = "$firstName $lastName",
      email = email,
      phone = phone,
      imagePath = imagePath,
   )
