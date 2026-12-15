package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

/** Serialisierbarer Key für den Root Entry des Single-Backstacks. */
@Serializable
data object PeopleKey : NavKey

/**
 * Key für einen Editor-Visit. Ohne Personen-ID öffnet er
 * das Formular zum Anlegen.
 */
@Serializable
data class PersonKey(
   val personId: String? = null,
   // entryId unterscheidet Visits derselben Person und bleibt
   // bei State Restoration erhalten.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * NavKeys enthalten nur die zur Zielbestimmung nötigen Werte. Serialisierung
 * ermöglicht das Sichern des Backstacks; Formular und Bildsession gehören
 * zum ViewModel des jeweiligen Eintrags statt in den Navigationsschlüssel.
 */
