package de.rogallab.mobile.ui.cars.input_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.ui.common.EditorMode

@Immutable
data class CarUiState(
   val form: CarForm = CarForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
   // Nur LoadFailed setzt diesen Wert.
   val loadFailure: CarLoadFailure? = null,
   // Die Auswahl des Verkäufers lädt unabhängig vom Fahrzeug.
   val people: List<PersonSelectItem> = emptyList(),
   val isPeopleLoading: Boolean = false,
   val peopleLoadFailure: String? = null,
)
