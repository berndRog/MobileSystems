package de.rogallab.mobile.ui.cars.create_update

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.PersonSelectItem

@Immutable
data class CarUiState(
   val form: CarForm = CarForm(),
   val isNew: Boolean = true,
   val mode: CarEditorMode = CarEditorMode.Ready,
   // Die Auswahl des Verkäufers lädt unabhängig vom Fahrzeug.
   val people: List<PersonSelectItem> = emptyList(),
   val isPeopleLoading: Boolean = false,
   val peopleLoadFailure: String? = null,
)
