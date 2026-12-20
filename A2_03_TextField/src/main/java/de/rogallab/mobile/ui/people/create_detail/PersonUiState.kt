package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

// Der UiState enthält alles, was der Screen zeigt. Hier ist das nur das
// Formular.
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
)
