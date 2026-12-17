package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable

// Werte für die Auswahl eines Autos in der Probefahrt
@Immutable
data class CarSelectItem(
   val id: String,
   val displayName: String,
)
