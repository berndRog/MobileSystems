package de.rogallab.mobile.ui.tdrives.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.TDriveListItem

// Fahrer- und Fahrzeugnamen sind Teil von TDriveListItem;
// separate Personen- und Fahrzeuglisten werden nicht mehr benötigt.
@Immutable
data class TDrivesUiState(
   val tDrives: List<TDriveListItem> = emptyList(),
   val isLoading: Boolean = false,
   val loadFailure: String? = null,
)
