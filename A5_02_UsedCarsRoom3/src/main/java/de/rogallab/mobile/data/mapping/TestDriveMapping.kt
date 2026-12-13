package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.local.dtos.TDriveDto
import de.rogallab.mobile.data.readmodels.TDriveListRow
import de.rogallab.mobile.domain.entities.TDrive
import de.rogallab.mobile.domain.readmodels.TDriveListItem

// Schreibseite: Persistenzmodell <-> Domain-Entität.
// Kein requireNotNull mehr: Die Domain-Entität erlaubt nur gültige Probefahrten.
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

// Leseseite: Abfrageergebnis -> Projektion.
fun TDriveListRow.toTDriveListItem(): TDriveListItem =
   TDriveListItem(
      id = tDrive.id,
      driverFullName = driverFullName,
      carDisplayName = carDisplayName,
      start = tDrive.start,
      isCompleted = tDrive.isCompleted,
   )
