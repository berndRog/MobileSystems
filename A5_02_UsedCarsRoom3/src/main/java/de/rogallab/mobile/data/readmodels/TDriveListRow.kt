package de.rogallab.mobile.data.readmodels

import androidx.room3.Embedded
import de.rogallab.mobile.data.local.dtos.TDriveDto

// Abfrageergebnis von ITDriveDao.observeAllWithDriverAndCar(), keine Tabelle.
// driverFullName und carDisplayName werden durch SQL-Aliase befüllt.
data class TDriveListRow(
   @Embedded val tDrive: TDriveDto,
   val driverFullName: String,
   val carDisplayName: String,
)
