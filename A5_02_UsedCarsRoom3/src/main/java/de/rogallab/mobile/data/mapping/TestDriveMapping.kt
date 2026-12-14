package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.local.dtos.TDriveDto
import de.rogallab.mobile.data.readmodels.TDriveListRow
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.readmodels.TDriveListItem

// Das Repository bildet TDriveDto und die Domain-Entität TDrive aufeinander ab.
// Fahrer und Fahrzeug sind bereits im DTO Pflichtfelder.
fun TDriveDto.toTestDrive(): TDrive =
   TDrive(
      id = id,
      personId = personId,
      carId = carId,
      start = start,
      isCompleted = isCompleted,
   )

fun TDrive.toTestDriveDto(): TDriveDto =
   TDriveDto(
      id = id,
      personId = personId,
      carId = carId,
      start = start,
      isCompleted = isCompleted,
   )

// Das ReadModel bildet Abfrageergebnisse direkt auf Anzeigeprojektionen ab.
fun TDriveListRow.toTDriveListItem(): TDriveListItem =
   TDriveListItem(
      id = tDrive.id,
      driverFullName = driverFullName,
      carDisplayName = carDisplayName,
      start = tDrive.start,
      isCompleted = tDrive.isCompleted,
   )
