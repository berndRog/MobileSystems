package de.rogallab.mobile.ui.cars.create_update

import androidx.compose.runtime.Immutable
import de.rogallab.mobile.shared.domain.utilities.newUuid

// Das Formular hält die Eingaben, auch unfertige. Der Preis bleibt deshalb ein
// Text.
@Immutable
data class CarForm(
   val manufacturer: String = "",
   val model: String = "",
   val priceInput: String = "",
   val imagePaths: List<String> = emptyList(),
   val personId: String? = null,          // Verkäufer
   val id: String = newUuid(),
)
