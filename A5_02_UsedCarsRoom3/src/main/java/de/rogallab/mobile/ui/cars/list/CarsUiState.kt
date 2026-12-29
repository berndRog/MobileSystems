package de.rogallab.mobile.ui.cars.list

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.CarListItem

@Immutable
data class CarsUiState(
   val isLoading: Boolean = false,
   val listItems: List<CarListItem> = emptyList(),
   val loadFailure: String? = null,
)
