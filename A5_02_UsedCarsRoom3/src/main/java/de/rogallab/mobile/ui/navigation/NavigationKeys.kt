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

// Icons und Labels werden über Getter bereitgestellt
// und nicht mit den Keys serialisiert.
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

// Die Reihenfolge bestimmt die BottomNavigation. Der erste Key
// ist die Startdestination.
// Die Konfiguration bleibt für die Zuordnung der gespeicherten Backstacks
// und Decorators stabil.
val topLevelKeys: List<TopLevelKey> = listOf(PeopleKey, CarsKey, TDrivesKey)

@Serializable
data class PersonKey(
   val personId: String? = null,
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
 * Didaktik und Lernziele
 *
 * People, Cars und TDrives sind Wurzeln unabhängiger Historien.
 * People bleibt Startseite. Die Reihenfolge muss für die positionsgebundene
 * Wiederherstellung von Backstacks und Decorators stabil bleiben.
 * Getter halten UI-Metadaten aus der Serialisierung heraus; selected hebt
 * die Auswahl in der BottomNavigation hervor. Fachliche IDs bestimmen
 * die Entität, entryId den konkreten restaurierbaren Besuch. Ein Fahrzeug
 * kann im People-Stack liegen: Der Provider bindet seinen Besitzer;
 * der Fachtyp des Keys bestimmt weder Herkunft noch Navigationshistorie.
 */
