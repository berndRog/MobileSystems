package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class TopLevel { PEOPLE, CARS, TDRIVES }

@Serializable
data object PeopleKey : NavKey

@Serializable
data class PersonKey(
   val personId: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

@Serializable
data object CarsKey : NavKey

@Serializable
data class CarKey(
   val carId: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

@Serializable
data object TDrivesKey : NavKey

@Serializable
data class TDriveKey(
   val tDriveId: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey
