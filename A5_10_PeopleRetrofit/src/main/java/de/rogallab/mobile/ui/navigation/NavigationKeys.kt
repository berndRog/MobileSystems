package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

// PeopleKey ist der einzige Root Entry des Backstacks.
@Serializable
data object PeopleKey : NavKey

// Der NavKey enthält die ID für den Einzelabruf. Bildauswahl und Formular
// liegen im ViewModel.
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
 * PeopleKey ist die Wurzel eines einzigen Backstacks, kein künstlicher Tab.
 * personId bestimmt die Person für den REST-Einzelabruf;
 * entryId identifiziert den restaurierbaren Formularbesuch.
 * Jeder neue Besuch erhält eine eigene ID. REST-Antworten, fachliche Bestände,
 * Formular und Bildsession gehören nicht in Keys.
 */
