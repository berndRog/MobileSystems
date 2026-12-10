package de.rogallab.mobile.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.People
import androidx.navigation3.runtime.NavKey
import de.rogallab.mobile.R
import kotlinx.serialization.Serializable
import java.util.UUID

// Top-level key of this app (TopLevelKey is defined in TopLevelKey.kt).
@Serializable
data object PeopleKey : TopLevelKey {
   // Getters without backing fields: UI data is not serialized with the key.
   override val selectedIcon get() = Icons.Filled.People
   override val unselectedIcon get() = Icons.Outlined.People
   override val labelRes get() = R.string.people_list
}

/** Only one tab: the people list is the start tab; the app shows no bottom bar. */
val topLevelKeys: List<TopLevelKey> = listOf(PeopleKey)

/** One editor destination: null selects create mode, an id selects loading/editing. */
@Serializable
data class PersonKey(
   val personId: String? = null,
   // A visit is distinct from the person; serialization preserves restored identity.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * Diese Datei enthält die app-spezifischen Keys. A5_10 ist der einfachste Fall:
 * ein einziger Top-Level-Key und damit ein einziger Backstack. Der gemeinsame
 * Navigationskern gilt unverändert; mit nur einem Tab gibt es keine BottomNavigation.
 * NavKeys enthalten nur die zur Zielbestimmung nötigen Werte. Formular und Bildsession
 * gehören zum ViewModel des jeweiligen Eintrags statt in den Navigationsschlüssel.
 */
