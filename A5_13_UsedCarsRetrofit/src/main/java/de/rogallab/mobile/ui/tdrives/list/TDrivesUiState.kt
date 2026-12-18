package de.rogallab.mobile.ui.tdrives.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.TDriveListItem

// TDriveListItem enthält die Namen von Fahrer und Auto. Die Liste braucht
// deshalb keine eigenen Listen für Personen und Autos.
@Immutable
data class TDrivesUiState(
   val listItems: List<TDriveListItem> = emptyList(),
   val isLoading: Boolean = false,
   val loadFailure: String? = null,
)
