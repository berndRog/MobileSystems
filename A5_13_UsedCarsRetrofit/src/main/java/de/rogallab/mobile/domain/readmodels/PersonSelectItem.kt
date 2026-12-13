package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable

// Projektion zur Personenauswahl für Verkäufer oder Probefahrer.
// selectionName hat das Format "lastName, firstName" und dient auch der Suche.
@Immutable
data class PersonSelectItem(
   val id: String,
   val selectionName: String,
)