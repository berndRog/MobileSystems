package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

/** Serialisierbare Root-Destination, die im Navigation-3-Backstack erhalten bleibt */
@Serializable
data object PeopleKey : NavKey

/** Eine Editor-Destination: null wählt Create, eine ID wählt Laden und Bearbeiten. */
@Serializable
data class PersonKey(
   val personId: String? = null,
   // Ein Visit ist von der Person unabhängig; Serialisierung erhält die wiederhergestellte Identität.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * NavKeys enthalten nur die zur Zielbestimmung nötigen Werte.
 * Serialisierung ermöglicht das Sichern des Backstacks; Formular und Bildsession
 * gehören zum ViewModel des jeweiligen Eintrags statt in den Navigationsschlüssel.
 */
