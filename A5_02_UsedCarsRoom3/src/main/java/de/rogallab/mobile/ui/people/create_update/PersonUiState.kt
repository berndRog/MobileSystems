package de.rogallab.mobile.ui.people.create_update

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.SellerCarItem

@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val mode: PersonEditorMode = PersonEditorMode.Ready,
   // Die Autos lädt erst der Button "Angebotene Fahrzeuge".
   val cars: List<SellerCarItem> = emptyList(),
   val isCarsLoading: Boolean = false,
)
