package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable

// Werte für die Auswahl von Verkäufer oder Fahrer. selectionName hat die Form
// „Nachname, Vorname“ und dient auch der Suche.
@Immutable
data class PersonSelectItem(
   val id: String,
   val selectionName: String,
)
