package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

// Die Personenliste ist der einzige Root Entry; diese App hat keine Top-Level-Auswahl.
@Serializable
data object PeopleKey : NavKey

// Nur die Such-ID übergeben; REST-Responses und Bildzustand bleiben im Fachbereich.
@Serializable
data class PersonKey(
   val personId: String? = null,
   // Ein Visit ist von der Person unabhängig; Serialisierung erhält die wiederhergestellte Identität.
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
