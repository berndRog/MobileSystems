package de.rogallab.mobile.ui.tdrives.create_update

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.PersonSelectItem

@Immutable
data class TDriveUiState(
   val form: TDriveForm = TDriveForm(),
   val isNew: Boolean = true,
   val mode: TDriveEditorMode = TDriveEditorMode.Ready,
   // Personen und Autos laden unabhängig voneinander.
   val people: List<PersonSelectItem> = emptyList(),
   val isPeopleLoading: Boolean = false,
   val peopleLoadFailure: String? = null,
   val cars: List<CarSelectItem> = emptyList(),
   val isCarsLoading: Boolean = false,
   val carsLoadFailure: String? = null,
)
