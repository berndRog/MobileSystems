package de.rogallab.mobile.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.People
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.R
import de.rogallab.mobile.shared.ui.navigation.multiple.TopLevelKey
import java.util.UUID
import kotlinx.serialization.Serializable

// Getter speichern keinen Wert. Icon und Text werden deshalb nicht mit dem Key
// gesichert.
@Serializable
data object PeopleKey : TopLevelKey {
   override val icon get() = Icons.Filled.People
   override val labelRes get() = R.string.navigation_people
}

@Serializable
data object CarsKey : TopLevelKey {
   override val icon get() = Icons.Filled.DirectionsCar
   override val labelRes get() = R.string.navigation_cars
}

@Serializable
data object TDrivesKey : TopLevelKey {
   override val icon get() = Icons.Filled.Event
   override val labelRes get() = R.string.navigation_test_drives
}

// Die Reihenfolge gilt auch für die BottomNavigation. Der erste Key ist das
// Startziel.
val topLevelKeys: List<TopLevelKey> = listOf(PeopleKey, CarsKey, TDrivesKey)

// Ohne personId öffnet der Key ein leeres Formular.
@Serializable
data class PersonKey(
   val personId: String? = null,
   // entryId unterscheidet zwei Visits derselben Person. State Restoration
   // stellt sie wieder her.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

@Serializable
data class CarKey(
   val carId: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

@Serializable
data class TDriveKey(
   val tDriveId: String? = null,
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik
 * Diese App hat drei Tabs. Jeder Tab besitzt einen eigenen Backstack. Ein
 * TopLevelKey ist das erste Ziel eines Tabs und liefert Icon und Text für die
 * BottomNavigation.
 *
 * PersonKey, CarKey und TDriveKey öffnen einen Editor. Ihr Typ legt nicht fest,
 * in welchem Tab sie liegen. Ein Auto lässt sich aus der Autoliste öffnen, aber
 * auch aus dem Editor seines Verkäufers. Im zweiten Fall liegt der CarKey im
 * Backstack der Personen.
 *
 * Lernziele
 * - Sie können TopLevelKeys von anderen Keys unterscheiden.
 * - Sie können erklären, warum jeder Visit eine eigene ID braucht.
 */
