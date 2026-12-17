package de.rogallab.mobile.data.readmodels

import androidx.room3.Embedded
import de.rogallab.mobile.data.local.dtos.TDriveDto

// Eine Zeile aus dem JOIN von TDrive, Person und Car. Embedded übernimmt alle
// Spalten der Probefahrt. Die beiden Namen kommen aus den Aliasen im SQL.
data class TDriveListRow(
   @Embedded val tDrive: TDriveDto,
   val driverFullName: String,
   val carDisplayName: String,
)
