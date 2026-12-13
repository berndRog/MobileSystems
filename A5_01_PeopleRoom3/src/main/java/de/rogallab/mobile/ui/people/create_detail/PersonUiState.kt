package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

/**
 * Persistent editor rendering state: raw form, operation flags and load outcome.
 * isSaving and isEditingImages support UI guards; ViewModel guards enforce them too.
 * Messages and navigation requests travel as effects rather than state fields.
 */
@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val isLoading: Boolean = false,
   val isSaving: Boolean = false,
   val isEditingImages: Boolean = false,
   val loadFailure: PersonLoadFailure? = null,
)

/*
 * Didaktik und Lernziele
 *
 * UiState beschreibt, was Compose wiederholt darstellen darf.
 * Das Formular und ein Ladefehler bleiben lesbar, während einmalige Meldungen
 * und Navigation über PersonEffect transportiert werden.
 */
