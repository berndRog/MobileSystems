package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.entities.Person

@Immutable
data class PersonUiState(
   val person: Person = Person(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
   val loadFailure: PersonLoadFailure? = null,
)

/*
 * Didaktik und Lernziele
 *
 * - Saving beschreibt einen laufenden Speichervorgang im UiState.
 * - LoadFailed hält die Ursache bis zum nächsten Ladeversuch sichtbar.
 */
