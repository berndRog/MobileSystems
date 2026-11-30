package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.PersonDto
import de.rogallab.mobile.domain.entities.Person

/** Map JSON values to the domain; imageUrl is only a local path string in A5_10. */
fun PersonDto.toPerson(): Person =
   Person(
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imagePath = imageUrl,
      id = id,
   )

/** Copy values into the transport model without reading or uploading image bytes. */
fun Person.toPersonDto(): PersonDto =
   PersonDto(
      id = id,
      firstName = firstName,
      lastName = lastName,
      email = email,
      phone = phone,
      imageUrl = imagePath,
   )

/** Build display values from the repository snapshot without another HTTP request. */
fun Person.toPersonListItem(): de.rogallab.mobile.domain.readmodels.PersonListItem =
   de.rogallab.mobile.domain.readmodels.PersonListItem(
      id = id,
      fullName = "$firstName $lastName",
      email = email,
      phone = phone,
      imagePath = imagePath,
   )
