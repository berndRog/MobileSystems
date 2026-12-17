package de.rogallab.mobile.ui.tdrives.input_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import de.rogallab.mobile.ui.common.EditorMode

@Immutable
data class TDriveUiState(
   val form: TDriveForm = TDriveForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
   // Nur LoadFailed setzt diesen Wert.
   val loadFailure: TDriveLoadFailure? = null,
   // Fahrer und Fahrzeuge laden unabhängig voneinander.
   val people: List<PersonSelectItem> = emptyList(),
   val isPeopleLoading: Boolean = false,
   val peopleLoadFailure: String? = null,
   val cars: List<CarSelectItem> = emptyList(),
   val isCarsLoading: Boolean = false,
   val carsLoadFailure: String? = null,
)
