package de.rogallab.mobile.testing

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import de.rogallab.mobile.data.local.database.AppDatabase
import de.rogallab.mobile.data.local.dtos.CarDto
import de.rogallab.mobile.data.local.dtos.PersonDto
import de.rogallab.mobile.data.local.dtos.TDriveDto
import kotlin.time.Instant

// Room checks foreign keys and indices like on the device.
fun inMemoryDatabase(): AppDatabase =
   Room.inMemoryDatabaseBuilder<AppDatabase>(
      ApplicationProvider.getApplicationContext<Context>(),
   )
      .setDriver(AndroidSQLiteDriver())
      .build()

fun personDto(id: String, firstName: String, lastName: String) =
   PersonDto(id, firstName, lastName, null, null, null)

fun carDto(
   id: String,
   personId: String?,
   model: String,
   imagePaths: List<String> = emptyList(),
) = CarDto(id, "VW", model, 12000, imagePaths, personId)

fun tDriveDto(
   id: String,
   personId: String,
   carId: String,
   start: String = "2026-08-04T12:30:00Z",
) = TDriveDto(id, personId, carId, Instant.parse(start), false)
