package de.rogallab.mobile.ui.people.create_detail

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.domain.readmodels.SellerCarItem
import de.rogallab.mobile.ui.common.EditorMode

@Immutable
data class PersonUiState(
   val form: PersonForm = PersonForm(),
   val isNew: Boolean = true,
   val mode: EditorMode = EditorMode.Ready,
   // Nur LoadFailed setzt diesen Wert.
   val loadFailure: PersonLoadFailure? = null,
   // Die Fahrzeuge lädt erst der Button "Angebotene Fahrzeuge".
   val cars: List<SellerCarItem> = emptyList(),
   val isCarsLoading: Boolean = false,
)
