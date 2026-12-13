package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

/** Serializable root destination retained by the Navigation 3 back stack. */
@Serializable
data object PeopleKey : NavKey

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
 * NavKeys enthalten nur die zur Zielbestimmung nötigen Werte.
 * Serialisierung ermöglicht das Sichern des Backstacks; Formular und Bildsession
 * gehören zum ViewModel des jeweiligen Eintrags statt in den Navigationsschlüssel.
 */
