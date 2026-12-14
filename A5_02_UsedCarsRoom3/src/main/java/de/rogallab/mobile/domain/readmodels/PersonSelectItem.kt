package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable

// Projektion für die Verkäufer- oder Fahrerauswahl.
// selectionName hat das Format „Nachname, Vorname“ und dient auch der Suche.
@Immutable
data class PersonSelectItem(
   val id: String,
   val selectionName: String,
)