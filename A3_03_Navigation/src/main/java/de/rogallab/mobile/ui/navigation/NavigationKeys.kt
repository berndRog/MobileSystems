package de.rogallab.mobile.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data object PeopleKey : NavKey

// Ohne personId öffnet der Key ein leeres Formular.
@Serializable
data class PersonKey(
   val personId: String? = null,
   // entryId unterscheidet zwei Visits derselben Person. State Restoration
   // stellt sie wieder her.
   val entryId: String = UUID.randomUUID().toString(),
) : NavKey

/*
 * Didaktik
 * Navigation 3 beschreibt jedes Ziel mit einem Key. Der Backstack ist eine
 * Liste solcher Keys. Ein Key enthält nur die Werte, die das Ziel bestimmen.
 * Das Formular gehört zum ViewModel und nicht in den Key.
 *
 * Die Keys sind serialisierbar. Android kann den Backstack dadurch sichern
 * und später wiederherstellen.
 *
 * Dieselbe Person kann zweimal nacheinander geöffnet werden. Die personId ist
 * dann gleich, die entryId nicht. So wirkt ein alter Callback nie auf den
 * neuen Visit.
 *
 * Lernziele
 * - Sie können Navigationsziele als serialisierbare Keys beschreiben.
 * - Sie können erklären, warum jeder Visit eine eigene ID braucht.
 */
