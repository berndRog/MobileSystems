package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable

// Projektion zur Fahrzeugauswahl im Probefahrtformular.
@Immutable
data class CarSelectItem(
   val id: String,
   val displayName: String,
)
