package de.rogallab.mobile.ui.tdrives.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.TDriveListItem

// TDriveListItem enthält Fahrer- und Fahrzeugnamen.
// Die UI benötigt dafür keine eigenen Personen- und Fahrzeuglisten.
@Immutable
data class TDrivesUiState(
   val listItems: List<TDriveListItem> = emptyList(),
   val isLoading: Boolean = false,
   val loadFailure: String? = null,
)
