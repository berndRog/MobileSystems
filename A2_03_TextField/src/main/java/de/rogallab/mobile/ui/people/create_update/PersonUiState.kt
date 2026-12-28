package de.rogallab.mobile.ui.people.create_update

import androidx.compose.runtime.Immutable

// UiState enthält alles, was der Screen zeigt (= Formular)
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
)
