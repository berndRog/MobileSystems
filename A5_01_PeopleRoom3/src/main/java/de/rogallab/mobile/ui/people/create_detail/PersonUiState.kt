package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
   // Nur LoadFailed setzt diesen Wert.
   val loadFailure: PersonLoadFailure? = null,
)
