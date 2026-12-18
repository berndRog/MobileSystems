package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.TDriveDto
import de.rogallab.mobile.data.remote.dtos.TDriveListItemDto
import de.rogallab.mobile.domain.readmodels.TDriveListItem
import de.rogallab.mobile.domain.entities.TDrive

// Das Repository übersetzt zwischen TDriveDto und der Entity TDrive.
fun TDriveDto.toTestDrive(): TDrive = TDrive(
   id = id,
   personId = personId,
   carId = carId,
   start = start,
   isCompleted = isCompleted,
)

fun TDrive.toTestDriveDto(): TDriveDto = TDriveDto(
   id = id,
   personId = personId,
   carId = carId,
   start = start,
   isCompleted = isCompleted,
)

// Das ReadModel macht aus den Zeilen des Servers Werte für die Liste.
fun TDriveListItemDto.toTDriveListItem() = TDriveListItem(
   id = id,
   driverFullName = driverFullName,
   carDisplayName = carDisplayName,
   start = start,
   isCompleted = isCompleted,
)
