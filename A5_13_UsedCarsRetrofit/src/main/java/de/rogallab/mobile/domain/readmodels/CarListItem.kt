package de.rogallab.mobile.domain.readmodels

import androidx.compose.runtime.Immutable

// Werte für eine Zeile der Autoliste. Der Name des Verkäufers kommt aus der
// Tabelle Person.
@Immutable
data class CarListItem(
   val id: String,
   val displayName: String,
   val primaryImagePath: String?,
   val price: Int?,
   val sellerFullName: String?
)
