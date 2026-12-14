package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.SellerCarItem

@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   // Die angebotenen Fahrzeuge kommen bei Bedarf aus dem ICarReadModel.
   val cars: List<SellerCarItem> = emptyList(),
   val isNew: Boolean = true,
   val isLoading: Boolean = false,
   val isSaving: Boolean = false,
   val isEditingImages: Boolean = false,
   val loadFailure: PersonLoadFailure? = null,
   val isCarsLoading: Boolean = false,
   val carsLoadFailure: String? = null,
)
