package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable

/**
 * Persistenter Darstellungs-State des Editors: rohes Formular, Operationsflags und Ladeergebnis
 * isSaving und isEditingImages unterstützen UI-Guards; ViewModel-Guards setzen diese ebenfalls durch.
 * Meldungen und Navigation werden als Effects statt als State-Felder übertragen.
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
