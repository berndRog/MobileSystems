package de.rogallab.mobile.data.readmodels

import androidx.room3.Embedded
import de.rogallab.mobile.data.local.dtos.CarDto

// Eine Zeile aus dem JOIN von Car und Person. Embedded übernimmt alle Spalten
// des Autos. Der Name des Verkäufers kommt aus dem Alias im SQL.
data class CarListRow(
   @Embedded val car: CarDto,
   val sellerFullName: String?,
)
