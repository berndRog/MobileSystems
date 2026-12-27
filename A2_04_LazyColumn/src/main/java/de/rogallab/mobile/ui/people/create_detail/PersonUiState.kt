package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

// Der UiState enthält alles, was der Screen zeigt.
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
)
