package de.rogallab.mobile.data.readmodels

import androidx.room3.Embedded
import de.rogallab.mobile.data.local.dtos.TDriveDto

// Enthält eine Abfragezeile aus ITDriveDao.observeAllWithDriverAndCar().
// SQL-Aliasse ordnen den Fahrer- und Fahrzeugnamen den Properties
// driverFullName und carDisplayName zu.
data class TDriveListRow(
   @Embedded val tDrive: TDriveDto,
   val driverFullName: String,
   val carDisplayName: String,
)
