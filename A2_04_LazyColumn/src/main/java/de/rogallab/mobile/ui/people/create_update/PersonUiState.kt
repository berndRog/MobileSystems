package de.rogallab.mobile.ui.people.create_update

import androidx.compose.runtime.Immutable

// UiState: alles, was der Screen zeigt
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
)
