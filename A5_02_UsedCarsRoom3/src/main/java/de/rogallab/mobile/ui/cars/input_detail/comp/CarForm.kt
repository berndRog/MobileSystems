package de.rogallab.mobile.ui.cars.input_detail.comp

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.shared.domain.utilities.newUuid

// UI-Modell zum Anlegen und Bearbeiten eines Fahrzeugs.
// Hält rohe Eingabewerte; diese können bis Save unvollständig oder ungültig sein.
@Immutable
data class CarForm(
   val id: String = newUuid(),
   val manufacturer: String = "",
   val model: String = "",
   val priceInput: String = "",
   val imagePaths: List<String> = emptyList(),
   val personId: String? = null,          // Verkäufer
)
