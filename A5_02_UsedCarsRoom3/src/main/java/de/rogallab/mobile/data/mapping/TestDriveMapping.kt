package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.local.dtos.TDriveDto
import de.rogallab.mobile.data.readmodels.TDriveListRow
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.readmodels.TDriveListItem

// Das Repository übersetzt zwischen TDriveDto und der Entity TDrive.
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

// Das ReadModel macht aus den Zeilen Werte für die Liste.
fun TDriveListRow.toTDriveListItem(): TDriveListItem =
   TDriveListItem(
      id = tDrive.id,
      driverFullName = driverFullName,
      carDisplayName = carDisplayName,
      start = tDrive.start,
      isCompleted = tDrive.isCompleted,
   )
