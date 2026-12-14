package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

/**
 * Hält Rohwerte, Status laufender Operationen und Ladefehler
 * für die Darstellung. isSaving und isEditingImages steuern die Bedienbarkeit.
 * Das ViewModel prüft diese Flags zusätzlich. Einmalige Meldungen
 * und Navigation werden als Effects übergeben.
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
