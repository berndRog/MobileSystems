package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

// The people list is the sole root; this app has no top-level selection.
@Serializable
data object PeopleKey : NavKey

// Pass only the lookup ID; REST responses and image state stay in the feature.
@Serializable
data class PersonKey(
   val personId: String? = null,
   // A visit is distinct from the person; serialization preserves restored identity.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik und Lernziele
 *
 * PeopleKey ist die Wurzel eines einzigen Backstacks, kein künstlicher Tab.
 * personId bestimmt die Person für den REST-Einzelabruf; entryId identifiziert
 * den restaurierbaren Formularbesuch. Jeder neue Besuch erhält eine eigene ID.
 * REST-Antworten, fachliche Bestände, Formular und Bildsession gehören nicht in Keys.
 */
